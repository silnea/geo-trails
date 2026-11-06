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

import com.ericafenyo.geotrails.domain.model.RecordedPosition
import com.ericafenyo.geotrails.infrastructure.tracking.local.GpsReadingDao
import com.ericafenyo.geotrails.infrastructure.tracking.local.GpsReadingEntity
import com.ericafenyo.geotrails.infrastructure.tracking.local.PauseEventDao
import com.ericafenyo.geotrails.infrastructure.tracking.local.LiveTrailDao
import com.ericafenyo.geotrails.infrastructure.tracking.local.PauseEventEntity
import com.ericafenyo.geotrails.infrastructure.tracking.local.LiveTrailEntity
import com.ericafenyo.geotrails.domain.model.TransportMode
import com.ericafenyo.geotrails.domain.model.LiveTrail
import com.ericafenyo.geotrails.domain.model.RoutePoint
import com.ericafenyo.geotrails.domain.model.TripStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant

class LiveTrailLocalDataSource(
  private val dao: LiveTrailDao,
  private val pauseEventDao: PauseEventDao,
  private val gpsReadingDao: GpsReadingDao,
) {

  suspend fun insert(entity: LiveTrailEntity) = dao.insert(entity)

  suspend fun update(entity: LiveTrailEntity) = dao.update(entity)

  suspend fun getById(id: String): LiveTrailEntity? = dao.getById(id)

  suspend fun getTrip(id: String): LiveTrail? = dao.getById(id)?.toDomain()

  suspend fun insertPosition(tripId: String, position: RecordedPosition) = gpsReadingDao.insert(
    GpsReadingEntity(
      tripId = tripId,
      timestamp = position.timestampMillis,
      latitude = position.latitude,
      longitude = position.longitude,
      accuracy = position.accuracyMetres,
      speed = position.speedMetresPerSecond ?: 0f,
      speedAccuracy = null,
      bearing = position.bearingDegrees ?: 0f,
      altitude = position.altitudeMetres,
    )
  )

  suspend fun getRoute(tripId: String): List<RoutePoint> =
    gpsReadingDao.getByTripId(tripId).map { RoutePoint(it.latitude, it.longitude, it.altitude) }

  fun observeActiveTrip(): Flow<LiveTrail?> = dao.observeActiveTrip().map { it?.toDomain() }

  suspend fun insertPauseEvent(tripId: String) {
    pauseEventDao.insert(PauseEventEntity(tripId = tripId, startMs = System.currentTimeMillis()))
  }

  suspend fun closePauseEvent(tripId: String) {
    pauseEventDao.closeOpenEvent(tripId = tripId, endMs = System.currentTimeMillis())
  }

  fun observeTotalPausedMs(tripId: String): Flow<Long> = pauseEventDao.observeTotalPausedMs(tripId)
}

private fun LiveTrailEntity.toDomain(): LiveTrail = LiveTrail(
  id = id,
  userId = userId,
  status = TripStatus.valueOf(status),
  transportMode = transportMode?.let { TransportMode.valueOf(it) },
  startTime = Instant.ofEpochMilli(startTime),
  endTime = endTime?.let { Instant.ofEpochMilli(it) },
)
