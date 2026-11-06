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
import com.ericafenyo.geotrails.domain.interactor.tracking.ObserveElapsedTimeInteractor
import com.ericafenyo.geotrails.domain.interactor.tracking.TrailRecordingSession
import com.ericafenyo.geotrails.domain.model.RecordingBlocker
import com.ericafenyo.geotrails.domain.model.RecordingStatus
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
  private val observeElapsedTime: ObserveElapsedTimeInteractor,
  private val labelTrip: LabelTripInteractor,
  private val session: TrailRecordingSession,
) : ViewModel(), Store<TrackerUiState, TrackingScreenAction> {

  private val _navigationEvent = Channel<TrackerNavigationEvent>(Channel.BUFFERED)
  val navigationEvent = _navigationEvent.receiveAsFlow()

  // The repository only subtracts pauses once they are closed, so while paused the elapsed time
  // would keep climbing. The screen holds the last recording value instead.
  private var elapsedWhileRecording = 0L

  // Built once. A getter would hand each recomposition a new flow that restarts at Loading,
  // which tears down and recreates the map every tick.
  override val state: StateFlow<TrackerUiState> = combine(
    session.status,
    observeElapsedTime.observe(),
  ) { status: RecordingStatus, elapsedMs: Long ->
    val shownMs = when (status) {
      RecordingStatus.Recording -> elapsedMs.also { elapsedWhileRecording = it }
      RecordingStatus.Idle -> elapsedMs.also { elapsedWhileRecording = 0L }
      RecordingStatus.Paused, is RecordingStatus.Blocked -> elapsedWhileRecording
    }
    TrackerUiState.Success(
      isRecording = status == RecordingStatus.Recording,
      // Blocked shows as paused: nothing is being recorded until the blocker clears.
      isPaused = status == RecordingStatus.Paused || status is RecordingStatus.Blocked,
      elapsedMs = shownMs,
      blocker = (status as? RecordingStatus.Blocked)?.blocker,
    )
  }.stateIn(
    scope = viewModelScope,
    // M-4: WhileSubscribed — stops the ticker when no UI observers are active
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = TrackerUiState.Loading,
  )

  override fun dispatch(action: TrackingScreenAction) {
    when (action) {
      START -> viewModelScope.launch { session.start()?.let { reportBlocker(it) } }
      PAUSE -> viewModelScope.launch { session.pause() }
      RESUME -> viewModelScope.launch { session.resume()?.let { reportBlocker(it) } }
      STOP -> viewModelScope.launch {
        session.stop()?.let { tripId -> _navigationEvent.send(TrackerNavigationEvent.EditTrail(tripId)) }
      }
      is LABEL_TRIP -> viewModelScope.launch {
        labelTrip(LabelTripParams(tripId = action.tripId, mode = action.mode))
        _navigationEvent.send(TrackerNavigationEvent.EditTrail(action.tripId))
      }
      // M-5: OPEN_CAMERA is handled by the UI layer (Map.kt) before dispatch reaches here
      TrackingScreenAction.OPEN_CAMERA -> Unit
      // Lock is screen-local UI state in Map.kt and never reaches here.
      TrackingScreenAction.TOGGLE_LOCK -> Unit
    }
  }

  /** Re-reads permissions and the location switch. Called when the screen resumes. */
  fun recheck() = session.recheck()

  private suspend fun reportBlocker(blocker: RecordingBlocker) {
    _navigationEvent.send(TrackerNavigationEvent.Blocked(blocker))
  }
}

// M-3: sealed interface + data object Loading
sealed interface TrackerUiState {
  data object Loading : TrackerUiState

  data class Success(
    val isRecording: Boolean,
    val isPaused: Boolean,
    val elapsedMs: Long,
    /** Why recording is interrupted, or null. */
    val blocker: RecordingBlocker?,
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

  /** Recording could not start or resume; the screen asks for what is missing. */
  data class Blocked(val blocker: RecordingBlocker) : TrackerNavigationEvent
}
