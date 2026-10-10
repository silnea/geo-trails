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

import com.ericafenyo.geotrails.infrastructure.tracking.local.AccelerometerReadingDao
import com.ericafenyo.geotrails.infrastructure.tracking.local.SensorReadingDao
import com.ericafenyo.geotrails.infrastructure.tracking.local.AccelerometerReadingEntity
import com.ericafenyo.geotrails.infrastructure.tracking.local.SensorReadingEntity
import com.ericafenyo.geotrails.domain.repository.SensorRepository

/**
 * M-8: Implements [SensorRepository] by delegating to the two Room DAOs.
 *
 * Lives in :data:tracking so that :feature:tracking never needs to import :database directly.
 */
class SensorRepositoryImpl(
  private val accelDao: AccelerometerReadingDao,
  private val sensorDao: SensorReadingDao,
) : SensorRepository {

  override suspend fun insertAccelerometerReading(
    tripId: String,
    timestamp: Long,
    x: Float,
    y: Float,
    z: Float,
  ) {
    accelDao.insert(
      AccelerometerReadingEntity(
        tripId = tripId,
        timestamp = timestamp,
        x = x,
        y = y,
        z = z,
      )
    )
  }

  override suspend fun insertSensorReading(
    tripId: String,
    timestamp: Long,
    sensorType: String,
    x: Float?,
    y: Float?,
    z: Float?,
    w: Float?,
  ) {
    sensorDao.insert(
      SensorReadingEntity(
        tripId = tripId,
        timestamp = timestamp,
        sensorType = sensorType,
        valueX = x,
        valueY = y,
        valueZ = z,
        valueW = w,
      )
    )
  }
}
