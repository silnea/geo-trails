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

import com.ericafenyo.geotrails.model.Trail
import com.ericafenyo.geotrails.model.TransportMode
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
      startTime = now.minus(2, ChronoUnit.HOURS),
      endTime = now.minus(1, ChronoUnit.HOURS).minus(15, ChronoUnit.MINUTES),
      altitude = 45.0,
      distance = 5200.0,
      duration = 2700,
      speed = 1.93,
      calories = 320,
      image = "",
      transportMode = TransportMode.WALK,
    ),
    Trail(
      id = "sample-trail-002",
      title = "Bike to Work",
      description = "Daily commute by bicycle along the river.",
      startTime = now.minus(1, ChronoUnit.DAYS),
      endTime = now.minus(1, ChronoUnit.DAYS).plus(35, ChronoUnit.MINUTES),
      altitude = 78.0,
      distance = 12400.0,
      duration = 2100,
      speed = 5.9,
      calories = 480,
      image = "",
      transportMode = TransportMode.BIKE,
    ),
    Trail(
      id = "sample-trail-003",
      title = "Weekend Hike",
      description = "A long hike in the hills with friends.",
      startTime = now.minus(3, ChronoUnit.DAYS),
      endTime = now.minus(3, ChronoUnit.DAYS).plus(3, ChronoUnit.HOURS),
      altitude = 320.0,
      distance = 15800.0,
      duration = 10800,
      speed = 1.46,
      calories = 890,
      image = "",
      transportMode = TransportMode.WALK,
    ),
    Trail(
      id = "sample-trail-004",
      title = "City Drive",
      description = "Drove across town for errands.",
      startTime = now.minus(5, ChronoUnit.DAYS),
      endTime = now.minus(5, ChronoUnit.DAYS).plus(45, ChronoUnit.MINUTES),
      altitude = 15.0,
      distance = 22000.0,
      duration = 2700,
      speed = 8.15,
      calories = 0,
      image = "",
      transportMode = TransportMode.CAR,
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
