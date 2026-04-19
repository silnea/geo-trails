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
import com.ericafenyo.geotrails.database.entity.PauseEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PauseEventDao {

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insert(event: PauseEventEntity)

  /** Returns the open pause event (endMs = null) for the given trip, if any. */
  @Query("SELECT * FROM pause_events WHERE trip_id = :tripId AND end_ms IS NULL LIMIT 1")
  suspend fun getOpenEvent(tripId: String): PauseEventEntity?

  /** Closes the open pause event by setting its end time. */
  @Query("UPDATE pause_events SET end_ms = :endMs WHERE trip_id = :tripId AND end_ms IS NULL")
  suspend fun closeOpenEvent(tripId: String, endMs: Long)

  /**
   * Emits the total paused milliseconds for a trip.
   * Only counts closed events (endMs IS NOT NULL).
   * Returns 0 if no closed events exist.
   */
  @Query("SELECT COALESCE(SUM(end_ms - start_ms), 0) FROM pause_events WHERE trip_id = :tripId AND end_ms IS NOT NULL")
  fun observeTotalPausedMs(tripId: String): Flow<Long>
}