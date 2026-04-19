/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2026 Eric Afenyo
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

package com.ericafenyo.geotrails.ui.screens.diary

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ericafenyo.geotrails.database.dao.GpsReadingDao
import com.ericafenyo.geotrails.database.dao.LiveTrailDao
import com.ericafenyo.geotrails.database.dao.TrailDao
import com.ericafenyo.geotrails.database.entity.TrailEntity
import com.ericafenyo.geotrails.model.TransportMode
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.Instant

class EditTrailViewModel(
  savedStateHandle: SavedStateHandle,
  private val liveTrailDao: LiveTrailDao,
  private val gpsReadingDao: GpsReadingDao,
  private val trailDao: TrailDao,
) : ViewModel() {

  private val tripId: String = checkNotNull(savedStateHandle["tripId"])

  private val _state = MutableStateFlow(EditTrailUiState())
  val state: StateFlow<EditTrailUiState> = _state.asStateFlow()

  private val _navigationEvent = Channel<EditTrailNavigationEvent>(Channel.BUFFERED)
  val navigationEvent = _navigationEvent.receiveAsFlow()

  init {
    loadTrip()
  }

  private fun loadTrip() {
    viewModelScope.launch {
      val liveTrail = liveTrailDao.getById(tripId)
      if (liveTrail == null) {
        Timber.w("No LiveTrailEntity found for tripId=%s", tripId)
        return@launch
      }

      val gpsReadings = gpsReadingDao.getByTripId(tripId)

      // Compute metrics from GPS data
      val distance = computeDistance(gpsReadings.map { it.latitude to it.longitude })
      val startTime = liveTrail.startTime
      val endTime = liveTrail.endTime ?: System.currentTimeMillis()
      val durationSeconds = (endTime - startTime) / 1000
      val avgSpeed = if (durationSeconds > 0) distance / durationSeconds else 0.0
      val maxAltitude = gpsReadings.mapNotNull { it.altitude }.maxOrNull() ?: 0.0

      val transportMode = liveTrail.transportMode?.let {
        runCatching { TransportMode.valueOf(it) }.getOrNull()
      }

      _state.update {
        it.copy(
          tripId = tripId,
          transportMode = transportMode,
          startTime = Instant.ofEpochMilli(startTime),
          endTime = Instant.ofEpochMilli(endTime),
          distance = distance,
          durationSeconds = durationSeconds,
          averageSpeed = avgSpeed,
          altitude = maxAltitude,
          isLoaded = true,
        )
      }
    }
  }

  fun dispatch(action: EditTrailAction) {
    when (action) {
      is EditTrailAction.UpdateTitle -> {
        _state.update { it.copy(title = action.title) }
      }
      is EditTrailAction.UpdateDescription -> {
        _state.update { it.copy(description = action.description) }
      }
      is EditTrailAction.Save -> save()
      is EditTrailAction.PickPhoto -> {
        // Photo picking not yet implemented
      }
    }
  }

  private fun save() {
    val current = _state.value
    if (current.isSaving) return

    _state.update { it.copy(isSaving = true) }

    viewModelScope.launch {
      try {
        val entity = TrailEntity(
          id = current.tripId,
          title = current.title.ifBlank { "Untitled Trail" },
          description = current.description,
          speed = current.averageSpeed,
          duration = current.durationSeconds,
          distance = current.distance,
          calories = estimateCalories(current.durationSeconds, current.transportMode),
          startTime = current.startTime,
          endTime = current.endTime,
          imagePath = "",
          transportMode = current.transportMode?.name,
          altitude = current.altitude,
        )
        trailDao.insert(entity)
        Timber.d("Trail saved: id=%s title=%s", entity.id, entity.title)

        _navigationEvent.send(EditTrailNavigationEvent.SaveComplete)
      } catch (e: Exception) {
        Timber.e(e, "Failed to save trail")
        _state.update { it.copy(isSaving = false) }
      }
    }
  }

  private fun computeDistance(points: List<Pair<Double, Double>>): Double {
    if (points.size < 2) return 0.0
    var total = 0.0
    for (i in 1 until points.size) {
      total += haversine(
        points[i - 1].first, points[i - 1].second,
        points[i].first, points[i].second
      )
    }
    return total
  }

  private fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371000.0 // Earth radius in meters
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
      Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
      Math.sin(dLon / 2) * Math.sin(dLon / 2)
    val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
    return r * c
  }

  private fun estimateCalories(durationSeconds: Long, mode: TransportMode?): Int {
    // Simple MET-based estimate: calories = MET * weight(kg) * hours
    // Assuming average weight of 70 kg
    val hours = durationSeconds / 3600.0
    val met = when (mode) {
      TransportMode.WALK -> 3.5
      TransportMode.BIKE -> 6.8
      TransportMode.CAR, TransportMode.BUS, TransportMode.METRO, TransportMode.TRAIN -> 1.3
      TransportMode.STILL -> 1.0
      null -> 2.0
    }
    return (met * 70.0 * hours).toInt()
  }
}

data class EditTrailUiState(
  val tripId: String = "",
  val title: String = "",
  val description: String = "",
  val transportMode: TransportMode? = null,
  val startTime: Instant = Instant.EPOCH,
  val endTime: Instant = Instant.EPOCH,
  val distance: Double = 0.0,
  val durationSeconds: Long = 0,
  val averageSpeed: Double = 0.0,
  val altitude: Double = 0.0,
  val isSaving: Boolean = false,
  val isLoaded: Boolean = false,
) {
  val formattedDistance: String
    get() {
      return if (distance >= 1000) {
        "%.1f km".format(distance / 1000)
      } else {
        "%.0f m".format(distance)
      }
    }

  val formattedDuration: String
    get() {
      val h = durationSeconds / 3600
      val m = (durationSeconds % 3600) / 60
      val s = durationSeconds % 60
      return "%02d:%02d:%02d".format(h, m, s)
    }

  val formattedSpeed: String
    get() = "%.1f km/h".format(averageSpeed * 3.6)
}

sealed interface EditTrailAction {
  data class UpdateTitle(val title: String) : EditTrailAction
  data class UpdateDescription(val description: String) : EditTrailAction
  data object Save : EditTrailAction
  data object PickPhoto : EditTrailAction
}

sealed interface EditTrailNavigationEvent {
  data object SaveComplete : EditTrailNavigationEvent
}
