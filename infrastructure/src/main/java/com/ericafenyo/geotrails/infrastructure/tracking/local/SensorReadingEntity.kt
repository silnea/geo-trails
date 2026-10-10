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
 * A reading from a supplementary sensor collected at ~1 Hz during a trip.
 *
 * Covers: gyroscope, barometer, magnetometer, gravity, rotation vector.
 * These sensors are not used in the initial Random Forest classifier but are
 * collected for future research and extended model experiments.
 *
 * Field mapping by sensor type:
 *
 * | sensorType       | valueX       | valueY       | valueZ       | valueW            |
 * |------------------|--------------|--------------|--------------|-------------------|
 * | GYROSCOPE        | rad/s x-axis | rad/s y-axis | rad/s z-axis | null              |
 * | PRESSURE         | hPa          | null         | null         | null              |
 * | MAGNETIC_FIELD   | µT x-axis    | µT y-axis    | µT z-axis    | null              |
 * | GRAVITY          | m/s² x-axis  | m/s² y-axis  | m/s² z-axis  | null              |
 * | ROTATION_VECTOR  | x*sin(θ/2)   | y*sin(θ/2)   | z*sin(θ/2)   | cos(θ/2) optional |
 */
@Entity(
  tableName = "sensor_readings",
  indices = [Index(value = ["trip_id", "sensor_type", "timestamp"])]
)
data class SensorReadingEntity(
  @PrimaryKey(autoGenerate = true)
  @ColumnInfo(name = "id")
  val id: Long = 0,

  @ColumnInfo(name = "trip_id")
  val tripId: String,

  /** Acquisition time in epoch milliseconds. */
  @ColumnInfo(name = "timestamp")
  val timestamp: Long,

  /** Sensor type identifier. One of the SensorType constants. */
  @ColumnInfo(name = "sensor_type")
  val sensorType: String,

  @ColumnInfo(name = "value_x")
  val valueX: Float?,

  @ColumnInfo(name = "value_y")
  val valueY: Float?,

  @ColumnInfo(name = "value_z")
  val valueZ: Float?,

  /** Fourth component — only used for ROTATION_VECTOR (cos(θ/2)). */
  @ColumnInfo(name = "value_w")
  val valueW: Float?,
) {
  companion object {
    const val TYPE_GYROSCOPE = "GYROSCOPE"
    const val TYPE_PRESSURE = "PRESSURE"
    const val TYPE_MAGNETIC_FIELD = "MAGNETIC_FIELD"
    const val TYPE_GRAVITY = "GRAVITY"
    const val TYPE_ROTATION_VECTOR = "ROTATION_VECTOR"
  }
}
