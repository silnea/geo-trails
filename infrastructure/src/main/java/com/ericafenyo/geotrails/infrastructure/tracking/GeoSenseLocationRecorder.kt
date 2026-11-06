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

package com.ericafenyo.geotrails.infrastructure.tracking

import android.content.Context
import android.os.SystemClock
import com.ericafenyo.geotrails.domain.model.RecordedPosition
import com.ericafenyo.geotrails.domain.model.RecordingBlocker
import com.ericafenyo.geotrails.domain.model.RecordingStatus
import com.ericafenyo.geotrails.domain.repository.LocationRecorder
import com.silnea.geosense.BlockReason
import com.silnea.geosense.android.GeoSense
import com.silnea.geosense.android.blockingReason
import com.silnea.geosense.android.fixes
import com.silnea.geosense.data.Fix
import com.silnea.geosense.manual.RecordingEvent
import com.silnea.geosense.manual.RecordingState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * [LocationRecorder] on the geo-sense SDK's manual recorder.
 *
 * Requires `GeoSense.install` to have run, which `App.onCreate` does before anything is injected.
 */
class GeoSenseLocationRecorder(
  private val context: Context,
  scope: CoroutineScope,
) : LocationRecorder {

  private val sense: GeoSense get() = GeoSense.get()

  override val status: StateFlow<RecordingStatus> = sense.manual.state
    .map { it.toStatus() }
    .stateIn(scope, SharingStarted.Eagerly, sense.manual.state.value.toStatus())

  // The SDK replays the last fix to a new subscriber, which may be from an earlier trail; fixes
  // taken before this recording started are dropped.
  @Volatile
  private var recordingSince = Long.MAX_VALUE

  override val positions: Flow<RecordedPosition> = sense.fixes
    .filter { it.elapsedMillis >= recordingSince && sense.manual.state.value == RecordingState.Recording }
    .map { it.toPosition() }

  override fun blocker(): RecordingBlocker? = blockingReason(context)?.toBlocker()

  override fun start() {
    recordingSince = SystemClock.elapsedRealtime()
    sense.manual.dispatch(RecordingEvent.Start)
  }

  override fun pause() = sense.manual.dispatch(RecordingEvent.Pause)

  override fun resume() = sense.manual.dispatch(RecordingEvent.Resume)

  override fun stop() = sense.manual.dispatch(RecordingEvent.Stop)

  override fun recheck() = sense.recheck()
}

private fun RecordingState.toStatus(): RecordingStatus = when (this) {
  RecordingState.Idle -> RecordingStatus.Idle
  RecordingState.Recording -> RecordingStatus.Recording
  RecordingState.Paused -> RecordingStatus.Paused
  is RecordingState.Blocked -> RecordingStatus.Blocked(reason.toBlocker())
}

// NO_CONSENT is the automatic collector's; the manual recorder never blocks on it.
private fun BlockReason.toBlocker(): RecordingBlocker = when (this) {
  BlockReason.LOCATION_DISABLED -> RecordingBlocker.LOCATION_DISABLED
  BlockReason.MISSING_PERMISSION, BlockReason.NO_CONSENT -> RecordingBlocker.MISSING_PERMISSION
}

// A fix carries a monotonic time; the wall-clock time is recovered from how long ago it was taken.
private fun Fix.toPosition() = RecordedPosition(
  timestampMillis = System.currentTimeMillis() - (SystemClock.elapsedRealtime() - elapsedMillis),
  latitude = latitude,
  longitude = longitude,
  accuracyMetres = accuracyMetres,
  altitudeMetres = altitudeMetres,
  speedMetresPerSecond = speedMetresPerSecond,
  bearingDegrees = bearingDegrees,
)
