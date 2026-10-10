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

import com.ericafenyo.geotrails.domain.model.TransportMode

/**
 * M-2: Renamed from TrackerAction to TrackingScreenAction to distinguish UI-layer actions
 * from the internal service action strings (TrackerService.ACTION_*).
 *
 * M-3: sealed interface + data object — consistent with TrackerUiState and Kotlin best-practices.
 *
 * M-5: OPEN_CAMERA is wired to camera-permission launch in Map.kt.
 *      TOGGLE_LOCK is not yet implemented — kept in the sealed type so call sites compile.
 */
sealed interface TrackingScreenAction {
  data object START : TrackingScreenAction
  data object PAUSE : TrackingScreenAction
  data object RESUME : TrackingScreenAction
  data object STOP : TrackingScreenAction
  data object OPEN_CAMERA : TrackingScreenAction

  // TODO(M-5): implement screen-lock toggle for the tracking screen
  data object TOGGLE_LOCK : TrackingScreenAction

  data class LABEL_TRIP(val tripId: String, val mode: TransportMode) : TrackingScreenAction
}
