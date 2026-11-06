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

package com.ericafenyo.geotrails.domain.repository

import com.ericafenyo.geotrails.domain.model.RecordedPosition
import com.ericafenyo.geotrails.domain.model.RecordingBlocker
import com.ericafenyo.geotrails.domain.model.RecordingStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Port to the location engine that records a trail the user starts and stops by hand.
 *
 * Implemented in infrastructure on the geo-sense SDK's manual recorder. The commands return
 * immediately; watch [status] for the outcome.
 */
interface LocationRecorder {

  val status: StateFlow<RecordingStatus>

  /** Every fix while [status] is [RecordingStatus.Recording], and only those. */
  val positions: Flow<RecordedPosition>

  /** What prevents recording right now, or null. Check before [start] and ask for what is missing. */
  fun blocker(): RecordingBlocker?

  fun start()

  fun pause()

  fun resume()

  fun stop()

  /** Re-reads permissions and the location switch. Call when the screen returns to the foreground. */
  fun recheck()
}
