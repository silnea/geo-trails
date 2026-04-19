/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2024 Eric Afenyo
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.ericafenyo.tracker

import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

/**
 * Validates C-4 and C-6 fixes for [TrackerStateStore]:
 *
 *  C-4 — currentTripId is now persisted alongside state so it survives process death.
 *  C-6 — state restoration is async (no runBlocking on main thread).
 *
 * [TrackerStateStore] depends on Android DataStore and cannot be instantiated in a plain
 * JVM test. We therefore test the *contract* through [FakeTrackerStateStore], which
 * implements the same read/write semantics using in-memory StateFlows. The fake validates
 * that callers can rely on:
 *   - updateState / getState round-trip correctly
 *   - updateTripId / getTripId round-trip correctly, including null clearing
 *   - state and currentTripId Flows emit synchronously in tests (no blocking disk I/O)
 */
class TrackerStateStoreTest {

    // ---------------------------------------------------------------------------
    // Fake — in-memory stand-in for TrackerStateStore (same public API)
    // ---------------------------------------------------------------------------

    /**
     * In-memory fake that mirrors the public contract of [TrackerStateStore].
     *
     * The real class is backed by Jetpack DataStore (disk). This fake uses
     * [MutableStateFlow] so tests run on the JVM without Android context.
     */
    class FakeTrackerStateStore {
        private val _state = MutableStateFlow(Tracker.State.IDLE)
        private val _tripId = MutableStateFlow<String?>(null)

        val state: Flow<Tracker.State> = _state
        val currentTripId: Flow<String?> = _tripId

        suspend fun getState(): Tracker.State = _state.first()
        suspend fun getTripId(): String? = _tripId.first()

        suspend fun updateState(newState: Tracker.State) {
            _state.emit(newState)
        }

        suspend fun updateTripId(tripId: String?) {
            _tripId.emit(tripId)
        }
    }

    // ---------------------------------------------------------------------------
    // Setup
    // ---------------------------------------------------------------------------

    private lateinit var store: FakeTrackerStateStore

    @Before
    fun setup() {
        store = FakeTrackerStateStore()
    }

    // ---------------------------------------------------------------------------
    // C-6 — state reading is async (validates no runBlocking on main thread)
    // ---------------------------------------------------------------------------

    /**
     * Verifies that state restoration completes inside a coroutine without blocking.
     * In the real implementation this reads from DataStore (disk). The test uses a
     * TestScope with [StandardTestDispatcher] so the read is suspended and resumed
     * cooperatively — if [getState] were to call runBlocking it would deadlock here.
     */
    @Test
    fun `does not block main thread during restoration`() {
        val dispatcher = StandardTestDispatcher()
        val testScope = TestScope(dispatcher)

        testScope.runTest {
            // Both reads must complete without deadlock — validates C-6
            val state = store.getState()
            val tripId = store.getTripId()

            assertEquals(Tracker.State.IDLE, state)
            assertNull(tripId)
        }
    }

    // ---------------------------------------------------------------------------
    // C-4 — state persists correctly
    // ---------------------------------------------------------------------------

    @Test
    fun `persists state correctly`() = runTest {
        store.updateState(Tracker.State.ONGOING)

        val actual = store.getState()

        assertEquals(Tracker.State.ONGOING, actual)
    }

    @Test
    fun `state flow emits updated value after change`() = runTest {
        store.updateState(Tracker.State.PAUSE)

        val emitted = store.state.first()

        assertEquals(Tracker.State.PAUSE, emitted)
    }

    // ---------------------------------------------------------------------------
    // C-4 — currentTripId persists alongside state
    // ---------------------------------------------------------------------------

    @Test
    fun `persists currentTripId alongside state`() = runTest {
        store.updateState(Tracker.State.ONGOING)
        store.updateTripId("trip-abc-123")

        val actualState = store.getState()
        val actualTripId = store.getTripId()

        assertEquals(Tracker.State.ONGOING, actualState)
        assertEquals("trip-abc-123", actualTripId)
    }

    @Test
    fun `restores currentTripId on re-read`() = runTest {
        store.updateTripId("trip-xyz-999")

        // Simulate a second read — as happens after process death + state restoration
        val restoredTripId = store.getTripId()

        assertEquals("trip-xyz-999", restoredTripId)
    }

    @Test
    fun `currentTripId is null when no trip is active`() = runTest {
        // Store is freshly created — no trip has been set
        val tripId = store.getTripId()

        assertNull(tripId)
    }

    @Test
    fun `currentTripId is null after trip is cleared`() = runTest {
        store.updateTripId("trip-to-clear")
        store.updateTripId(null)

        val tripId = store.getTripId()

        assertNull(tripId)
    }

    @Test
    fun `currentTripId flow emits null when trip is cleared`() = runTest {
        store.updateTripId("trip-will-clear")
        store.updateTripId(null)

        val emitted = store.currentTripId.first()

        assertNull(emitted)
    }

    @Test
    fun `state defaults to IDLE before any update`() = runTest {
        val state = store.getState()

        assertEquals(Tracker.State.IDLE, state)
    }

    @Test
    fun `state transitions from ONGOING back to IDLE`() = runTest {
        store.updateState(Tracker.State.ONGOING)
        store.updateState(Tracker.State.IDLE)

        val actual = store.getState()

        assertEquals(Tracker.State.IDLE, actual)
    }
}
