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
import com.ericafenyo.geotrails.database.entity.SensorReadingEntity

@Dao
interface SensorReadingDao {

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insert(reading: SensorReadingEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAll(readings: List<SensorReadingEntity>)

  @Query("SELECT * FROM sensor_readings WHERE trip_id = :tripId ORDER BY timestamp ASC")
  suspend fun getByTripId(tripId: String): List<SensorReadingEntity>

  @Query("""
    SELECT * FROM sensor_readings
    WHERE trip_id = :tripId AND sensor_type = :sensorType
    ORDER BY timestamp ASC
  """)
  suspend fun getByTripIdAndType(tripId: String, sensorType: String): List<SensorReadingEntity>

  @Query("DELETE FROM sensor_readings WHERE trip_id = :tripId")
  suspend fun deleteByTripId(tripId: String)
}
