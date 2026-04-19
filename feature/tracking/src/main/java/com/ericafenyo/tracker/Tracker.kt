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

package com.ericafenyo.tracker

import android.content.Context

/**
 * Thin dispatcher for tracker actions.
 *
 * Responsible for one thing only: translating start/pause/resume/stop calls
 * into [TrackerService] intents. State is owned by [TrackerStateStore].
 *
 * Injected via Koin — do not instantiate directly.
 */
class Tracker(private val context: Context) {

  fun start()  = context.startService(TrackerService.intent(context, TrackerService.ACTION_START))
  fun pause()  = context.startService(TrackerService.intent(context, TrackerService.ACTION_PAUSE))
  fun resume() = context.startService(TrackerService.intent(context, TrackerService.ACTION_RESUME))
  fun stop()   = context.startService(TrackerService.intent(context, TrackerService.ACTION_STOP))

  enum class State { IDLE, ONGOING, PAUSE }
}
