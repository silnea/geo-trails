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

package com.ericafenyo.geotrails.infrastructure.trail

import com.ericafenyo.geotrails.infrastructure.trail.local.TrailDao
import com.ericafenyo.geotrails.infrastructure.trail.local.TrailEntity
import com.ericafenyo.geotrails.domain.model.Trail
import com.ericafenyo.geotrails.domain.model.TrailRecord
import com.ericafenyo.geotrails.domain.model.TrailStats

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class TrailLocalDataSource constructor(private val dao: TrailDao) {

  fun trail(uuid: String): Flow<Trail> = emptyFlow()

  fun trails(): Flow<List<Trail>> = emptyFlow()

  suspend fun getUnprocessedTrails(): List<Trail> = emptyList()

  suspend fun bulkInsert(trails: List<Trail>) {}

  suspend fun stats(): TrailStats {
    val trails = dao.getTrails()
    return TrailStats(
      totalTrails = trails.size,
      totalDistance = trails.sumOf { it.distance },
      totalCalories = trails.sumOf { it.calories },
    )
  }

  suspend fun insert(record: TrailRecord) {
    dao.insert(
      TrailEntity(
        id = record.id,
        title = record.title,
        description = record.description,
        speed = record.averageSpeed,
        duration = record.durationSeconds,
        distance = record.distance,
        calories = record.calories,
        startTime = record.startTime,
        endTime = record.endTime,
        imagePath = "",
        transportMode = record.transportMode?.name,
        altitude = record.altitude,
      )
    )
  }
}
