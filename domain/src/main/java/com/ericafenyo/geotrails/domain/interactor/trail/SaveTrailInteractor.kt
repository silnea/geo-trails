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

package com.ericafenyo.geotrails.domain.interactor.trail

import com.ericafenyo.geotrails.domain.base.ParameterizedInteractor
import com.ericafenyo.geotrails.domain.model.TrailRecord
import com.ericafenyo.geotrails.domain.model.TransportMode
import com.ericafenyo.geotrails.domain.model.TripSummary
import com.ericafenyo.geotrails.domain.repository.TrailRepository
import kotlinx.coroutines.CoroutineDispatcher

/**
 * Stores a finished trip as a trail, adding the user's title and description and an
 * estimate of the calories burned.
 */
class SaveTrailInteractor constructor(
  private val repository: TrailRepository,
  dispatcher: CoroutineDispatcher,
) : ParameterizedInteractor<SaveTrailInteractor.Params, Unit>(dispatcher) {

  data class Params(
    val summary: TripSummary,
    val title: String,
    val description: String,
  )

  override suspend fun execute(params: Params) {
    val summary = params.summary
    repository.save(
      TrailRecord(
        id = summary.tripId,
        title = params.title.ifBlank { "Untitled Trail" },
        description = params.description,
        transportMode = summary.transportMode,
        startTime = summary.startTime,
        endTime = summary.endTime,
        distance = summary.distance,
        durationSeconds = summary.durationSeconds,
        averageSpeed = summary.averageSpeed,
        altitude = summary.altitude,
        calories = estimateCalories(summary.durationSeconds, summary.transportMode),
      )
    )
  }

  /** Simple MET-based estimate: calories = MET * weight (kg) * hours, assuming 70 kg. */
  private fun estimateCalories(durationSeconds: Long, mode: TransportMode?): Int {
    val hours = durationSeconds / 3600.0
    val met = when (mode) {
      TransportMode.WALK -> 3.5
      TransportMode.BIKE -> 6.8
      TransportMode.RUN -> 9.8
      TransportMode.HIKE -> 6.0
      null -> 2.0
    }
    return (met * 70.0 * hours).toInt()
  }
}
