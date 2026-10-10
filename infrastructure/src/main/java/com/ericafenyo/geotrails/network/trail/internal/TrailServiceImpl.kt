/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2022 Eric Afenyo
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

package com.ericafenyo.geotrails.network.trail.internal

import com.ericafenyo.geotrails.domain.model.Trail
import com.ericafenyo.geotrails.domain.model.TransportMode
import com.ericafenyo.geotrails.network.trail.TrailService
import java.time.Instant
import java.time.temporal.ChronoUnit
import timber.log.Timber

private val sampleTrails: List<Trail> by lazy {
  val now = Instant.now()
  listOf(
    Trail(
      id = "sample-trail-001",
      title = "Morning Run",
      description = "A brisk morning jog through the park.",
      startTime = now.minus(2, ChronoUnit.HOURS).toString(),
      endTime = now.minus(1, ChronoUnit.HOURS).minus(15, ChronoUnit.MINUTES).toString(),
      transportMode = TransportMode.WALK,
    ),
    Trail(
      id = "sample-trail-002",
      title = "Bike to Work",
      description = "Daily commute by bicycle along the river.",
      startTime = now.minus(1, ChronoUnit.DAYS).toString(),
      endTime = now.minus(1, ChronoUnit.DAYS).plus(35, ChronoUnit.MINUTES).toString(),
      transportMode = TransportMode.BIKE,
    ),
    Trail(
      id = "sample-trail-003",
      title = "Weekend Hike",
      description = "A long hike in the hills with friends.",
      startTime = now.minus(3, ChronoUnit.DAYS).toString(),
      endTime = now.minus(3, ChronoUnit.DAYS).plus(3, ChronoUnit.HOURS).toString(),
      transportMode = TransportMode.WALK,
    ),
    Trail(
      id = "sample-trail-004",
      title = "Evening Run",
      description = "A steady run along the forest trails.",
      startTime = now.minus(5, ChronoUnit.DAYS).toString(),
      endTime = now.minus(5, ChronoUnit.DAYS).plus(45, ChronoUnit.MINUTES).toString(),
      transportMode = TransportMode.WALK,
    ),
  )
}

fun trailService() = object : TrailService {

  override suspend fun getTrails(): List<Trail> {
    Timber.d("getTrails() — returning %d sample trails", sampleTrails.size)
    return sampleTrails
  }

  override suspend fun getTrail(id: String): Trail {
    Timber.d("getTrail(id=%s)", id)
    return sampleTrails.find { it.id == id }
      ?: sampleTrails.first()
  }

  override suspend fun synchronizeTrails(trails: List<Trail>): List<Trail> {
    Timber.d("synchronizeTrails() — echoing %d trails back", trails.size)
    return trails
  }
}
