/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2021 Eric Afenyo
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

package com.ericafenyo.geotrails.domain.model

/**
 * A `Trail` represents a recorded outdoor activity session. Contains metadata only —
 * computed stats (distance, speed, calories, elevation) are derived server-side.
 */
data class Trail(
  /**
   * A unique identifier for the trail.
   */
  val id: String,
  /**
   * Represents the name or title of the trail.
   */
  val title: String,
  /**
   * A statement describing the trail.
   */
  val description: String,
  /**
   * Transport mode used during the trail (e.g. WALK, BIKE, RUN, HIKE).
   */
  val transportMode: TransportMode,
  /**
   * Represents the start date and time of the trail as an ISO-8601 string.
   */
  val startTime: String,
  /**
   * Represents the end date and time of the trail as an ISO-8601 string.
   */
  val endTime: String,
  /**
   * Raw GPS track points. Populated when fetched with include=track.
   */
  val tracks: List<TrackPoint> = emptyList(),
  /**
   * Semantic waypoints (rest stops, landmarks, etc). Populated when fetched with include=waypoints.
   */
  val waypoints: List<Waypoint> = emptyList(),
  /**
   * Sensor telemetry streams (IMU, HR, BARO). Populated when fetched with include=metrics.
   */
  val telemetry: List<Telemetry> = emptyList(),
)
