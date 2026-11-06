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

package com.ericafenyo.geotrails.domain.repository

import com.ericafenyo.geotrails.domain.model.TransportMode
import com.ericafenyo.geotrails.domain.model.LiveTrail
import com.ericafenyo.geotrails.domain.model.RecordedPosition
import com.ericafenyo.geotrails.domain.model.RoutePoint
import kotlinx.coroutines.flow.Flow

// M-7: Interface lives in :domain so the dependency arrow points data → domain, not the reverse.
interface TripRepository {
  /** Creates a new trip entity and returns its generated UUID. */
  suspend fun createTrip(userId: String): String

  /** Marks the trip as COMPLETED and records its end time. */
  suspend fun completeTrip(tripId: String)

  /** Attaches the user-selected transport mode label to a completed trip. */
  suspend fun labelTrip(tripId: String, mode: TransportMode)

  /** Emits the currently RECORDING trip, or null if no trip is active. */
  fun observeActiveTrip(): Flow<LiveTrail?>

  /** Opens a new pause event for the trip. Call when the user pauses tracking. */
  suspend fun recordPause(tripId: String)

  /** Closes the open pause event for the trip. Call when the user resumes tracking. */
  suspend fun recordResume(tripId: String)

  /**
   * Emits the total paused milliseconds for the given trip.
   * Only counts closed pause intervals (i.e. resume was called).
   */
  fun observeTotalPausedMs(tripId: String): Flow<Long>

  /** Returns the trip with the given id, or null if it does not exist. */
  suspend fun getTrip(tripId: String): LiveTrail?

  /** Appends one recorded position to the trip's route. */
  suspend fun addPosition(tripId: String, position: RecordedPosition)

  /** Returns the recorded positions of the trip, oldest first. */
  suspend fun getRoute(tripId: String): List<RoutePoint>
}
