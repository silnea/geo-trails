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

package com.ericafenyo.geotrails.repositories.trail.internal

import com.ericafenyo.geotrails.domain.model.Trail
import com.ericafenyo.geotrails.domain.model.TrailRecord
import com.ericafenyo.geotrails.domain.model.TrailStats
import com.ericafenyo.geotrails.network.trail.TrailService
import com.ericafenyo.geotrails.repositories.trail.TrailLocalDataSource
import com.ericafenyo.geotrails.domain.repository.TrailRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

fun trailRepository(
  service: TrailService,
  localSource: TrailLocalDataSource,
) = object : TrailRepository {

  override fun trails(): Flow<List<Trail>> {
    return flow { emit(service.getTrails()) }
//    return localSource.trails()
  }

  override fun trail(id: String): Flow<Trail> = flow {
    emit(service.getTrail(id))
  }

  override suspend fun updateTrails(refresh: Boolean): Boolean {
    if (!refresh) {
      return true
    }

    return runCatching { service.getTrails() }
      .onSuccess { trails -> localSource.bulkInsert(trails) }.isSuccess
  }

  override suspend fun stats(): TrailStats = localSource.stats()

  override suspend fun save(record: TrailRecord) = localSource.insert(record)
}
