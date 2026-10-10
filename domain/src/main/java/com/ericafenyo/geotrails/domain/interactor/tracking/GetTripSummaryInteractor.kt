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

package com.ericafenyo.geotrails.domain.interactor.tracking

import com.ericafenyo.geotrails.domain.base.ParameterizedInteractor
import com.ericafenyo.geotrails.domain.model.RoutePoint
import com.ericafenyo.geotrails.domain.model.TripSummary
import com.ericafenyo.geotrails.domain.repository.TripRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Computes the [TripSummary] of a trip from its recorded route.
 * Returns `null` when the trip does not exist.
 */
class GetTripSummaryInteractor constructor(
  private val repository: TripRepository,
  dispatcher: CoroutineDispatcher,
) : ParameterizedInteractor<String, TripSummary?>(dispatcher) {

  override suspend fun execute(params: String): TripSummary? {
    val trip = repository.getTrip(params) ?: return null
    val route = repository.getRoute(params)

    val distance = distanceOf(route)
    val startTime = trip.startTime
    val endTime = trip.endTime ?: java.time.Instant.now()
    val durationSeconds = (endTime.toEpochMilli() - startTime.toEpochMilli()) / 1000
    val averageSpeed = if (durationSeconds > 0) distance / durationSeconds else 0.0
    val maxAltitude = route.mapNotNull { it.altitude }.maxOrNull() ?: 0.0

    return TripSummary(
      tripId = trip.id,
      transportMode = trip.transportMode,
      startTime = startTime,
      endTime = endTime,
      distance = distance,
      durationSeconds = durationSeconds,
      averageSpeed = averageSpeed,
      altitude = maxAltitude,
    )
  }

  private fun distanceOf(points: List<RoutePoint>): Double {
    if (points.size < 2) return 0.0
    var total = 0.0
    for (i in 1 until points.size) {
      total += haversine(points[i - 1], points[i])
    }
    return total
  }

  /** Great-circle distance in meters. */
  private fun haversine(from: RoutePoint, to: RoutePoint): Double {
    val earthRadius = 6371000.0
    val dLat = Math.toRadians(to.latitude - from.latitude)
    val dLon = Math.toRadians(to.longitude - from.longitude)
    val a = sin(dLat / 2) * sin(dLat / 2) +
      cos(Math.toRadians(from.latitude)) * cos(Math.toRadians(to.latitude)) *
      sin(dLon / 2) * sin(dLon / 2)
    return earthRadius * 2 * atan2(sqrt(a), sqrt(1 - a))
  }
}
