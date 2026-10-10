/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2022 Eric Afenyo
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and, sell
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

package com.ericafenyo.geotrails.presentation.trail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ericafenyo.geotrails.domain.interactor.trail.TrailsInteractor
import com.ericafenyo.geotrails.domain.interactor.trail.UpdateTrailsInteractor
import com.ericafenyo.geotrails.domain.model.Trail
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrailViewModel(
  private val updateTrailsInteractor: UpdateTrailsInteractor,
  trailsInteractor: TrailsInteractor,
) : ViewModel() {
  private val isLoading: MutableStateFlow<Boolean> = MutableStateFlow(false)

  val state: StateFlow<TrailUiState> = trailsInteractor.observe()
    .map { trails ->
      if (trails.isEmpty()) {
        TrailUiState.Empty
      } else {
        TrailUiState.Success(trails)
      }
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = TrailUiState.Loading
    )

  init {
    viewModelScope.launch {
      isLoading.value = true
      updateTrailsInteractor.invoke().run {
        isLoading.value = false
      }
    }
  }
}

sealed class TrailUiState {
  object Loading : TrailUiState()
  object Empty : TrailUiState()
  data class Success(val trails: List<Trail> = emptyList()) : TrailUiState()
}
