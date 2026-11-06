/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2026 Eric Afenyo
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

package com.ericafenyo.geotrails.domain.interactor.tracking

import com.ericafenyo.geotrails.domain.model.RecordingBlocker
import com.ericafenyo.geotrails.domain.model.RecordingStatus
import com.ericafenyo.geotrails.domain.repository.LocationRecorder
import com.ericafenyo.geotrails.domain.repository.TripRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// TODO: the signed-in user's id once the login gate is back.
private const val LOCAL_USER_ID = "local"

/**
 * Records one trail at a time: drives the [LocationRecorder] and keeps the trip, its pauses and
 * its route in the [TripRepository] in step with it.
 *
 * A single instance for the app. Saving positions runs in [scope], the app scope, so a trail keeps
 * recording when the user leaves the tracking screen.
 */
class TrailRecordingSession(
  private val recorder: LocationRecorder,
  private val trips: TripRepository,
  private val scope: CoroutineScope,
) {

  val status: StateFlow<RecordingStatus> get() = recorder.status

  private val mutex = Mutex()
  private var tripId: String? = null
  private var saving: Job? = null

  /** @return what stopped the trail from starting, or null if it is recording. */
  suspend fun start(): RecordingBlocker? = mutex.withLock {
    recorder.blocker()?.let { return it }
    if (tripId != null) return null

    // A trip still marked RECORDING with no recorder behind it was cut off by process death.
    // Finish it, keeping what it recorded, rather than leaving two trips open.
    trips.observeActiveTrip().first()?.let { trips.completeTrip(it.id) }

    val id = trips.createTrip(userId = LOCAL_USER_ID)
    tripId = id
    // Subscribed before the recorder starts so the first fix is not missed.
    saving = scope.launch { recorder.positions.collect { trips.addPosition(id, it) } }
    recorder.start()
    null
  }

  suspend fun pause() = mutex.withLock {
    val id = tripId ?: return
    recorder.pause()
    trips.recordPause(id)
  }

  /** @return what stopped the trail from resuming, or null if it is recording again. */
  suspend fun resume(): RecordingBlocker? = mutex.withLock {
    recorder.blocker()?.let { return it }
    val id = tripId ?: return null
    recorder.resume()
    trips.recordResume(id)
    null
  }

  /** @return the id of the trail that was finished, or null if nothing was recording. */
  suspend fun stop(): String? = mutex.withLock {
    val id = tripId ?: trips.observeActiveTrip().first()?.id ?: return null
    recorder.stop()
    saving?.cancel()
    saving = null
    // Closes a pause still open when the user finished from Paused; a no-op otherwise.
    trips.recordResume(id)
    trips.completeTrip(id)
    tripId = null
    id
  }

  fun recheck() = recorder.recheck()
}
