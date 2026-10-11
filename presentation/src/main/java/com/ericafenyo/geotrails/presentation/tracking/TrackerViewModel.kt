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

package com.ericafenyo.geotrails.presentation.tracking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ericafenyo.geotrails.domain.interactor.tracking.LabelTripInteractor
import com.ericafenyo.geotrails.domain.interactor.tracking.LabelTripParams
import com.ericafenyo.geotrails.domain.interactor.tracking.ObserveActiveTripInteractor
import com.ericafenyo.geotrails.domain.interactor.tracking.ObserveElapsedTimeInteractor
import com.ericafenyo.geotrails.domain.model.LiveTrail
import com.ericafenyo.geotrails.domain.model.TripStatus
import com.ericafenyo.geotrails.ui.Store
import com.ericafenyo.geotrails.presentation.tracking.TrackingScreenAction.LABEL_TRIP
import com.ericafenyo.geotrails.presentation.tracking.TrackingScreenAction.PAUSE
import com.ericafenyo.geotrails.presentation.tracking.TrackingScreenAction.RESUME
import com.ericafenyo.geotrails.presentation.tracking.TrackingScreenAction.START
import com.ericafenyo.geotrails.presentation.tracking.TrackingScreenAction.STOP
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// M-2: Now implements Store<TrackerUiState, TrackingScreenAction>
class TrackerViewModel constructor(
  private val observeActiveTrip: ObserveActiveTripInteractor,
  private val observeElapsedTime: ObserveElapsedTimeInteractor,
  private val labelTrip: LabelTripInteractor,
) : ViewModel(), Store<TrackerUiState, TrackingScreenAction> {

  private val _navigationEvent = Channel<TrackerNavigationEvent>(Channel.BUFFERED)
  val navigationEvent = _navigationEvent.receiveAsFlow()

  // Built once. A getter would hand each recomposition a new flow that restarts at Loading,
  // which tears down and recreates the map every tick.
  override val state: StateFlow<TrackerUiState> = combine(
      observeActiveTrip.observe(),
      observeElapsedTime.observe(),
    ) { activeLiveTrail: LiveTrail?, elapsedMs: Long ->
      TrackerUiState.Success(
        isRecording = activeLiveTrail?.status == TripStatus.RECORDING,
        // TODO(geo-sense): pause state comes from the SDK once it replaces the old tracker.
        isPaused = false,
        elapsedMs = elapsedMs,
        showLabelSheet = activeLiveTrail?.status == TripStatus.COMPLETED,
        activeTripId = activeLiveTrail?.id,
      )
    }.stateIn(
      scope = viewModelScope,
      // M-4: WhileSubscribed — stops the ticker when no UI observers are active
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = TrackerUiState.Loading,
    )

  override fun dispatch(action: TrackingScreenAction) {
    when (action) {
      // TODO(geo-sense): start, stop, pause and resume call the SDK once it is wired in.
      START, STOP, PAUSE, RESUME -> Unit
      is LABEL_TRIP -> viewModelScope.launch {
        labelTrip(LabelTripParams(tripId = action.tripId, mode = action.mode))
        _navigationEvent.send(TrackerNavigationEvent.EditTrail(action.tripId))
      }
      // M-5: OPEN_CAMERA is handled by the UI layer (Map.kt) before dispatch reaches here
      TrackingScreenAction.OPEN_CAMERA -> Unit
      // M-5: TOGGLE_LOCK is not yet implemented — TODO on the action type itself
      TrackingScreenAction.TOGGLE_LOCK -> Unit
    }
  }
}

// M-3: sealed interface + data object Loading
sealed interface TrackerUiState {
  data object Loading : TrackerUiState

  data class Success(
    val isRecording: Boolean,
    val isPaused: Boolean,
    val elapsedMs: Long,
    /** True after a trip is stopped, until the user selects a transport mode label. */
    val showLabelSheet: Boolean,
    val activeTripId: String?,
  ) : TrackerUiState {
    val formattedElapsed: String
      get() {
        val totalSeconds = elapsedMs / 1_000
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return "%02d:%02d:%02d".format(h, m, s)
      }
  }
}

sealed interface TrackerNavigationEvent {
  data class EditTrail(val tripId: String) : TrackerNavigationEvent
}
