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

package com.ericafenyo.geotrails.domain.interactor.tracking

import com.ericafenyo.geotrails.domain.base.FlowInteractor
import com.ericafenyo.geotrails.domain.model.TripStatus
import com.ericafenyo.geotrails.domain.repository.TripRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

/**
 * Emits the active trip's elapsed time in milliseconds, updated every second.
 *
 * Derived from Trip.startTime and the sum of closed PauseEvents:
 *   elapsedMs = (now - startTime) - totalPausedMs
 *
 * Emits 0 when no trip is active.
 * flatMapLatest cancels the previous ticker automatically on state change.
 */
class ObserveElapsedTimeInteractor(
  private val repository: TripRepository,
  dispatcher: CoroutineDispatcher,
) : FlowInteractor<Long>(dispatcher) {

  override fun execute(): Flow<Long> = repository.observeActiveTrip()
    .flatMapLatest { trip ->
      if (trip?.status == TripStatus.RECORDING) {
        combine(
          repository.observeTotalPausedMs(trip.id),
          ticker(),
        ) { pausedMs, now ->
          (now - trip.startTime.toEpochMilli() - pausedMs).coerceAtLeast(0L)
        }
      } else {
        flowOf(0L)
      }
    }

  private fun ticker(): Flow<Long> = flow {
    while (true) {
      emit(System.currentTimeMillis())
      delay(1_000)
    }
  }
}
