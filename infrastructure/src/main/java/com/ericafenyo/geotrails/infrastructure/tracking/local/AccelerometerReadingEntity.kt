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

package com.ericafenyo.geotrails.infrastructure.tracking.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A single linear acceleration reading collected during a trip.
 *
 * Collection rule (Fourez et al., WCTR 2023):
 * Record a point only when BOTH conditions are met:
 *  - Detected acceleration has changed by ≥ 1 m/s² from the previous point
 *  - ≥ 1 second has elapsed since the previous point
 *
 * Source: [android.hardware.Sensor.TYPE_LINEAR_ACCELERATION] — gravity already
 * removed by the OS.
 */
@Entity(
  tableName = "accelerometer_readings",
  indices = [Index(value = ["trip_id", "timestamp"])]
)
data class AccelerometerReadingEntity(
  @PrimaryKey(autoGenerate = true)
  @ColumnInfo(name = "id")
  val id: Long = 0,

  @ColumnInfo(name = "trip_id")
  val tripId: String,

  /** Acquisition time in epoch milliseconds. */
  @ColumnInfo(name = "timestamp")
  val timestamp: Long,

  /** X-axis linear acceleration in m/s² (gravity removed). */
  @ColumnInfo(name = "x")
  val x: Float,

  /** Y-axis linear acceleration in m/s² (gravity removed). */
  @ColumnInfo(name = "y")
  val y: Float,

  /** Z-axis linear acceleration in m/s² (gravity removed). */
  @ColumnInfo(name = "z")
  val z: Float,
)
