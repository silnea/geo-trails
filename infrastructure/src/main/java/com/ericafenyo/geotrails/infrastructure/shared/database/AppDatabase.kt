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

package com.ericafenyo.geotrails.infrastructure.shared.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.ericafenyo.geotrails.infrastructure.tracking.local.AccelerometerReadingDao
import com.ericafenyo.geotrails.infrastructure.trail.local.TrailDao
import com.ericafenyo.geotrails.infrastructure.tracking.local.GpsReadingDao
import com.ericafenyo.geotrails.infrastructure.tracking.local.PauseEventDao
import com.ericafenyo.geotrails.infrastructure.photo.local.PhotoDao
import com.ericafenyo.geotrails.infrastructure.tracking.local.SensorReadingDao
import com.ericafenyo.geotrails.infrastructure.settings.local.SettingsDao
import com.ericafenyo.geotrails.infrastructure.tracking.local.LiveTrailDao
import com.ericafenyo.geotrails.infrastructure.tracking.local.AccelerometerReadingEntity
import com.ericafenyo.geotrails.infrastructure.trail.local.TrailEntity
import com.ericafenyo.geotrails.infrastructure.tracking.local.GpsReadingEntity
import com.ericafenyo.geotrails.infrastructure.tracking.local.PauseEventEntity
import com.ericafenyo.geotrails.infrastructure.photo.local.PhotoEntity
import com.ericafenyo.geotrails.infrastructure.tracking.local.SensorReadingEntity
import com.ericafenyo.geotrails.infrastructure.settings.local.SettingsEntity
import com.ericafenyo.geotrails.infrastructure.tracking.local.LiveTrailEntity

@Database(
  entities = [
    TrailEntity::class,
    SettingsEntity::class,
    PhotoEntity::class,
    LiveTrailEntity::class,
    GpsReadingEntity::class,
    AccelerometerReadingEntity::class,
    SensorReadingEntity::class,
    PauseEventEntity::class,
  ],
  version = 4,
  exportSchema = false
)
@TypeConverters(
  Converters::class,
  InstantConverter::class,
  CoordinateConverter::class
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun getTrailDao(): TrailDao
  abstract fun settingsDao(): SettingsDao
  abstract fun photoDao(): PhotoDao
  abstract fun tripDao(): LiveTrailDao
  abstract fun pauseEventDao(): PauseEventDao
  abstract fun gpsReadingDao(): GpsReadingDao
  abstract fun accelerometerReadingDao(): AccelerometerReadingDao
  abstract fun sensorReadingDao(): SensorReadingDao

  companion object {
    private const val DB_NAME = "com.ericafenyo.geotrails.database.AppDatabase"

    @Volatile
    private var INSTANCE: AppDatabase? = null

    @JvmStatic
    fun getInstance(context: Context): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: createCacheDatabase(context)
          .also { INSTANCE = it }
      }
    }

    private fun createCacheDatabase(context: Context): AppDatabase {
      return Room.databaseBuilder(
        context,
        AppDatabase::class.java,
        DB_NAME
      ).fallbackToDestructiveMigration(true).build()
    }
  }
}
