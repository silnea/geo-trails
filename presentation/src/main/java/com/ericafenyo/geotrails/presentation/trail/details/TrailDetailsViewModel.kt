/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2022 Eric Afenyo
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

package com.ericafenyo.geotrails.presentation.trail.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ericafenyo.geotrails.domain.interactor.trail.TrailInteractor
import com.ericafenyo.geotrails.domain.model.Trail
import com.ericafenyo.geotrails.domain.base.getOrThrow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class TrailDetailsViewModel constructor(
  trailInteractor: TrailInteractor,
  savedStateHandle: SavedStateHandle,
) : ViewModel() {

  private val trailId: String = checkNotNull(savedStateHandle["trailId"])

  val state: StateFlow<TrailDetailsUiState> =
    trailInteractor.invoke(trailId).map {
      TrailDetailsUiState.Success(it.getOrThrow())
    }
      .stateIn(
        initialValue = TrailDetailsUiState.Loading,
        started = SharingStarted.Eagerly,
        scope = viewModelScope
      )
}

sealed class TrailDetailsUiState {
  object Loading : TrailDetailsUiState()
  data class Success(val trail: Trail) : TrailDetailsUiState()
}
