/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2026 Eric Afenyo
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
 * A sparse, semantically meaningful marker along a trail (e.g. rest stop, landmark).
 */
data class Waypoint(
  /** Latitude in decimal degrees. */
  val lat: Double,
  /** Longitude in decimal degrees. */
  val lng: Double,
  /** Unix timestamp in milliseconds. */
  val time: Long,
  /** Altitude in meters above sea level. */
  val altitude: Double? = null,
  /** Human-readable label describing the waypoint (e.g. "rest_stop"). */
  val label: String,
  /** Whether this waypoint was created by the user or inferred by ML. */
  val source: WaypointSource,
  /** Confidence score in [0.0, 1.0] for ML-generated waypoints. */
  val confidence: Double? = null,
)
