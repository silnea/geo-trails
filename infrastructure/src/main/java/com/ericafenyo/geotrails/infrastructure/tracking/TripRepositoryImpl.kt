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

package com.ericafenyo.geotrails.infrastructure.tracking

import com.ericafenyo.geotrails.infrastructure.tracking.local.LiveTrailEntity
import com.ericafenyo.geotrails.domain.model.TransportMode
import com.ericafenyo.geotrails.domain.model.LiveTrail
import com.ericafenyo.geotrails.domain.model.RecordedPosition
import com.ericafenyo.geotrails.domain.model.RoutePoint
import com.ericafenyo.geotrails.domain.model.TripStatus
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import com.ericafenyo.geotrails.domain.repository.TripRepository

class TripRepositoryImpl(
  private val localSource: LiveTrailLocalDataSource,
) : TripRepository {

  override suspend fun createTrip(userId: String): String {
    val tripId = UUID.randomUUID().toString()
    localSource.insert(
      LiveTrailEntity(
        id = tripId,
        userId = userId,
        status = TripStatus.RECORDING.name,
        transportMode = null,
        startTime = System.currentTimeMillis(),
        endTime = null,
      )
    )
    return tripId
  }

  override suspend fun completeTrip(tripId: String) {
    val entity = localSource.getById(tripId) ?: return
    localSource.update(
      entity.copy(
        status = TripStatus.COMPLETED.name,
        endTime = System.currentTimeMillis(),
      )
    )
  }

  override suspend fun labelTrip(tripId: String, mode: TransportMode) {
    val entity = localSource.getById(tripId) ?: return
    localSource.update(entity.copy(transportMode = mode.name))
  }

  override fun observeActiveTrip(): Flow<LiveTrail?> = localSource.observeActiveTrip()

  override suspend fun recordPause(tripId: String) = localSource.insertPauseEvent(tripId)

  override suspend fun recordResume(tripId: String) = localSource.closePauseEvent(tripId)

  override fun observeTotalPausedMs(tripId: String): Flow<Long> =
    localSource.observeTotalPausedMs(tripId)

  override suspend fun getTrip(tripId: String): LiveTrail? = localSource.getTrip(tripId)

  override suspend fun addPosition(tripId: String, position: RecordedPosition) =
    localSource.insertPosition(tripId, position)

  override suspend fun getRoute(tripId: String): List<RoutePoint> = localSource.getRoute(tripId)
}
