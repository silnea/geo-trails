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

package com.ericafenyo.geotrails.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ericafenyo.geotrails.database.entity.LiveTrailEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LiveTrailDao {

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insert(trip: LiveTrailEntity)

  @Update
  suspend fun update(trip: LiveTrailEntity)

  @Query("SELECT * FROM live_trails WHERE id = :id")
  suspend fun getById(id: String): LiveTrailEntity?

  @Query("SELECT * FROM live_trails ORDER BY start_time DESC")
  fun getAll(): Flow<List<LiveTrailEntity>>

  @Query("SELECT * FROM live_trails WHERE status = 'RECORDING' LIMIT 1")
  fun observeActiveTrip(): Flow<LiveTrailEntity?>
}
