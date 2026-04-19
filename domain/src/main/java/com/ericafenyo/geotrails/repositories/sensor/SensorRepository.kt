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

package com.ericafenyo.geotrails.repositories.sensor

// M-8: Interface lives in :domain so :feature:tracking does not need to import :database DAOs.
// Implementation wraps AccelerometerReadingDao + SensorReadingDao in :data:tracking.
interface SensorRepository {

  /** Persists a linear-acceleration reading for the given trip. */
  suspend fun insertAccelerometerReading(
    tripId: String,
    timestamp: Long,
    x: Float,
    y: Float,
    z: Float,
  )

  /**
   * Persists a supplementary sensor reading (gyroscope, barometer, etc.) for the given trip.
   *
   * @param sensorType One of the TYPE_* constants defined on this interface.
   */
  suspend fun insertSensorReading(
    tripId: String,
    timestamp: Long,
    sensorType: String,
    x: Float?,
    y: Float?,
    z: Float?,
    w: Float?,
  )

  companion object {
    const val TYPE_GYROSCOPE      = "GYROSCOPE"
    const val TYPE_PRESSURE       = "PRESSURE"
    const val TYPE_MAGNETIC_FIELD = "MAGNETIC_FIELD"
    const val TYPE_GRAVITY        = "GRAVITY"
    const val TYPE_ROTATION_VECTOR = "ROTATION_VECTOR"
  }
}
