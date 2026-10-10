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

import com.ericafenyo.geotrails.domain.base.ParameterizedInteractor
import com.ericafenyo.geotrails.domain.model.TransportMode
import com.ericafenyo.geotrails.domain.repository.TripRepository
import kotlinx.coroutines.CoroutineDispatcher

data class LabelTripParams(val tripId: String, val mode: TransportMode)

/**
 * Attaches a transport mode label to a completed trip.
 * Called from the post-trip label bottom sheet.
 */
class LabelTripInteractor(
  private val repository: TripRepository,
  dispatcher: CoroutineDispatcher,
) : ParameterizedInteractor<LabelTripParams, Unit>(dispatcher) {

  override suspend fun execute(params: LabelTripParams) {
    repository.labelTrip(tripId = params.tripId, mode = params.mode)
  }
}
