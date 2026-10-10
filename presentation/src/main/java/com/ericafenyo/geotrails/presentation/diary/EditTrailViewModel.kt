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

package com.ericafenyo.geotrails.presentation.diary

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ericafenyo.geotrails.domain.interactor.trail.SaveTrailInteractor
import com.ericafenyo.geotrails.domain.interactor.tracking.GetTripSummaryInteractor
import com.ericafenyo.geotrails.domain.model.TransportMode
import com.ericafenyo.geotrails.domain.model.TripSummary
import com.ericafenyo.geotrails.domain.base.Result
import com.ericafenyo.geotrails.domain.base.successOr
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
  private val getTripSummary: GetTripSummaryInteractor,
  private val saveTrail: SaveTrailInteractor,
) : ViewModel() {

  private val tripId: String = checkNotNull(savedStateHandle["tripId"])

  private var summary: TripSummary? = null

  private val _state = MutableStateFlow(EditTrailUiState())
  val state: StateFlow<EditTrailUiState> = _state.asStateFlow()

  private val _navigationEvent = Channel<EditTrailNavigationEvent>(Channel.BUFFERED)
  val navigationEvent = _navigationEvent.receiveAsFlow()

  init {
    loadTrip()
  }

  private fun loadTrip() {
    viewModelScope.launch {
      val loaded = getTripSummary(tripId).successOr(null)
      if (loaded == null) {
        Timber.w("No trip summary found for tripId=%s", tripId)
        return@launch
      }
      summary = loaded

      _state.update {
        it.copy(
          tripId = loaded.tripId,
          transportMode = loaded.transportMode,
          startTime = loaded.startTime,
          endTime = loaded.endTime,
          distance = loaded.distance,
          durationSeconds = loaded.durationSeconds,
          averageSpeed = loaded.averageSpeed,
          altitude = loaded.altitude,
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
    val tripSummary = summary ?: return
    if (current.isSaving) return

    _state.update { it.copy(isSaving = true) }

    viewModelScope.launch {
      val result = saveTrail(SaveTrailInteractor.Params(tripSummary, current.title, current.description))
      if (result is Result.Success) {
        Timber.d("Trail saved: id=%s", tripSummary.tripId)
        _navigationEvent.send(EditTrailNavigationEvent.SaveComplete)
      } else {
        Timber.e((result as? Result.Error)?.exception, "Failed to save trail")
        _state.update { it.copy(isSaving = false) }
      }
    }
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
