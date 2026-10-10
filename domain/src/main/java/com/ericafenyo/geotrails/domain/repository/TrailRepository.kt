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

package com.ericafenyo.geotrails.domain.repository

import com.ericafenyo.geotrails.domain.model.Trail
import com.ericafenyo.geotrails.domain.model.TrailRecord
import com.ericafenyo.geotrails.domain.model.TrailStats
import kotlinx.coroutines.flow.Flow

/**
 * Repository implementation serving as a single point of access to trail data.
 */
interface TrailRepository {

  /**
   * Returns available observable trails
   */
  fun trails(): Flow<List<Trail>>

  /**
   * Returns a specific trail
   *
   * @param id unique string identifying the trail.
   */
  fun trail(id: String): Flow<Trail>

  /**
   * Replace the local database with fresh data from the remote source.
   *
   * @param refresh force remote data fetching.
   *
   * @return 'true' if the update was successful.
   */
  suspend fun updateTrails(refresh: Boolean): Boolean

  /**
   * Returns totals across all recorded trails.
   */
  suspend fun stats(): TrailStats

  /**
   * Stores a finished trail locally.
   */
  suspend fun save(record: TrailRecord)
}
