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

package com.ericafenyo.geotrails.infrastructure.tracking.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Records each individual pause interval for a trip.
 *
 * A row is inserted with [endMs] = null when the user pauses.
 * [endMs] is set when the user resumes.
 *
 * A row with [endMs] = null indicates the app may have crashed during a pause —
 * that interval is excluded from the paused duration sum.
 *
 * Total paused duration = SUM(endMs - startMs) WHERE endMs IS NOT NULL
 */
@Entity(
  tableName = "pause_events",
  foreignKeys = [
    ForeignKey(
      entity = LiveTrailEntity::class,
      parentColumns = ["id"],
      childColumns = ["trip_id"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("trip_id")],
)
data class PauseEventEntity(
  @PrimaryKey(autoGenerate = true)
  @ColumnInfo(name = "id")
  val id: Long = 0,

  @ColumnInfo(name = "trip_id")
  val tripId: String,

  /** Epoch ms when the pause started. */
  @ColumnInfo(name = "start_ms")
  val startMs: Long,

  /** Epoch ms when the pause ended. Null if still paused or app crashed during pause. */
  @ColumnInfo(name = "end_ms")
  val endMs: Long? = null,
)