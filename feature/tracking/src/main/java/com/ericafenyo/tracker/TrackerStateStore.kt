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

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// File-level delegate — correct scope per Jetpack DataStore spec
private val Context.trackerDataStore by preferencesDataStore(name = "tracker_state")

/**
 * Single source of truth for tracker state.
 *
 * Owns the DataStore read/write path. Nothing else should read or write
 * tracker state — only [TrackerService] writes via [updateState], and
 * observers (ViewModel, Service) read via [state].
 *
 * Also persists [currentTripId] so that in-progress trips survive process death (C-4).
 *
 * Injected as a Koin singleton via [trackerModule].
 */
class TrackerStateStore(private val context: Context) {

  private val stateKey = stringPreferencesKey(STATE_KEY)
  private val tripIdKey = stringPreferencesKey(TRIP_ID_KEY)

  val state: Flow<Tracker.State> = context.trackerDataStore.data
    .map { prefs -> prefs[stateKey]?.let { Tracker.State.valueOf(it) } ?: Tracker.State.IDLE }

  /** Emits the persisted trip ID, or null when no trip is active. */
  val currentTripId: Flow<String?> = context.trackerDataStore.data
    .map { prefs -> prefs[tripIdKey] }

  /**
   * Suspends until the persisted state is read from DataStore.
   * Call inside a coroutine — never on the main thread (C-6).
   */
  suspend fun getState(): Tracker.State = state.first()

  /**
   * Suspends until the persisted trip ID is read from DataStore.
   * Call inside a coroutine — never on the main thread (C-6).
   */
  suspend fun getTripId(): String? = currentTripId.first()

  /**
   * Persists a new tracker state to DataStore.
   * Only [TrackerService] should call this.
   */
  suspend fun updateState(newState: Tracker.State) {
    context.trackerDataStore.edit { it[stateKey] = newState.name }
  }

  /**
   * Persists the active trip ID to DataStore.
   * Pass null to clear the stored ID when a trip ends.
   */
  suspend fun updateTripId(tripId: String?) {
    context.trackerDataStore.edit { prefs ->
      if (tripId != null) prefs[tripIdKey] = tripId
      else prefs.remove(tripIdKey)
    }
  }

  companion object {
    const val STATE_KEY = "com.ericafenyo.tracker.TRACKER_CURRENT_STATE"
    const val TRIP_ID_KEY = "com.ericafenyo.tracker.TRACKER_CURRENT_TRIP_ID"
  }
}
