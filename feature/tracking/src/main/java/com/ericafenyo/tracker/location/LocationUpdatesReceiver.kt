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

package com.ericafenyo.tracker.location

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ericafenyo.geotrails.database.dao.GpsReadingDao
import com.ericafenyo.geotrails.database.entity.GpsReadingEntity
import com.ericafenyo.geotrails.logger.Logger
import com.ericafenyo.tracker.TrackerStateStore
import com.ericafenyo.tracker.data.model.simplify
import com.ericafenyo.tracker.database.Cache
import com.ericafenyo.tracker.database.record.Record
import com.google.android.gms.location.LocationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Receiver for broadcasts sent by [LocationUpdatesAction] through pending intent.
 * Persists each GPS fix to [GpsReadingEntity] (new sensor pipeline) and to
 * [Cache] (legacy analysis pipeline).
 *
 * Reads the current trip ID from [TrackerStateStore] DataStore — survives process death (C-4).
 */
class LocationUpdatesReceiver : BroadcastReceiver(), KoinComponent {
  @Suppress("PrivatePropertyName") private val TAG = "LocationUpdatesReceiver"

  private val gpsReadingDao: GpsReadingDao by inject()
  private val stateStore: TrackerStateStore by inject()
  // M-9: injected via Koin — no more RecordCache.getInstance()
  private val recordCache: Cache<Record> by inject()

  override fun onReceive(context: Context, intent: Intent) {
    Logger.debug(context, TAG, "onReceive(context: $context, intent: $intent)")

    val locations = if (LocationResult.hasResult(intent)) {
      Logger.debug(context, TAG, "intent has location results, extracting it")
      LocationResult.extractResult(intent)?.locations
    } else {
      Logger.debug(context, TAG, "intent has not location results, returning null")
      null
    }

    if (locations.isNullOrEmpty()) {
      Logger.debug(context, TAG, "Location value is null, skipping")
      return
    }

    val location = locations.first()
    // C-4: read tripId from DataStore (persisted across process death)
    val tripId = runBlocking(Dispatchers.IO) { stateStore.getTripId() }

    runBlocking(Dispatchers.IO) {
      // Write to the new sensor pipeline if a trip is active
      if (tripId != null) {
        gpsReadingDao.insert(
          GpsReadingEntity(
            tripId = tripId,
            timestamp = location.time,
            latitude = location.latitude,
            longitude = location.longitude,
            accuracy = location.accuracy,
            speed = location.speed,
            speedAccuracy = if (location.hasSpeedAccuracy()) location.speedAccuracyMetersPerSecond else null,
            bearing = location.bearing,
            altitude = if (location.hasAltitude()) location.altitude else null,
          )
        )
      }

      // Keep writing to legacy RecordCache so existing analysis pipeline still works
      recordCache.put(Record.fromSimpleLocation(location.simplify()))
    }
  }
}
