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
 * A single GPS reading collected during a trip.
 *
 * Collection rule:
 * Record a point only when BOTH conditions are met:
 *  - User has moved ≥ 50 meters from the previous point
 *  - ≥ 10 seconds have elapsed since the previous point
 *
 * Source: [android.location.Location] via FusedLocationProviderClient.
 */
@Entity(
  tableName = "gps_readings",
  indices = [Index(value = ["trip_id", "timestamp"])]
)
data class GpsReadingEntity(
  @PrimaryKey(autoGenerate = true)
  @ColumnInfo(name = "id")
  val id: Long = 0,

  @ColumnInfo(name = "trip_id")
  val tripId: String,

  /** Acquisition time in epoch milliseconds. */
  @ColumnInfo(name = "timestamp")
  val timestamp: Long,

  /** WGS 84 latitude. */
  @ColumnInfo(name = "latitude")
  val latitude: Double,

  /** WGS 84 longitude. */
  @ColumnInfo(name = "longitude")
  val longitude: Double,

  /** Estimated horizontal accuracy in meters (1-sigma). */
  @ColumnInfo(name = "accuracy")
  val accuracy: Float,

  /** Speed in m/s computed from the previous point. */
  @ColumnInfo(name = "speed")
  val speed: Float,

  /** Estimated speed accuracy in m/s (API 26+). Null if unavailable. */
  @ColumnInfo(name = "speed_accuracy")
  val speedAccuracy: Float?,

  /** Bearing in degrees [0, 360) with respect to true North. */
  @ColumnInfo(name = "bearing")
  val bearing: Float,

  /** Altitude in meters above the WGS 84 reference ellipsoid. Null if unavailable. */
  @ColumnInfo(name = "altitude")
  val altitude: Double?,
)
