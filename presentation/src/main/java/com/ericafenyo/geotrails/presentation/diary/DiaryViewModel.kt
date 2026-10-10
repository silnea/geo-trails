/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2021 Eric Afenyo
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

package com.ericafenyo.geotrails.presentation.diary

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ericafenyo.geotrails.domain.interactor.trail.LoadTrailsInteractor
import com.ericafenyo.geotrails.domain.model.Trail
import com.ericafenyo.geotrails.presentation.shared.ui.UIState
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class DiaryViewModel constructor(
  private val loadTrailsInteractor: LoadTrailsInteractor
) : ViewModel() {
  private val _state = MutableLiveData<UIState>()
  val state: LiveData<UIState> get() = _state

  private val _syncing = MutableLiveData<Boolean>()
  val syncing: LiveData<Boolean> get() = _syncing

  private val _trails = MutableLiveData<List<Trail>>()
  val trails: LiveData<List<Trail>> get() = _trails

  init {
    loadTrails()
  }

  private fun loadTrails() {
    _state.value = UIState(loading = true)

    loadTrailsInteractor.observe()
      .onEach { result -> setTrailResults(result) }
      .launchIn(viewModelScope)
  }

  private fun setTrailResults(data: List<Trail>) {
    if (data.isEmpty()) {
      _trails.value = emptyList()
      _state.value = UIState(empty = true)
    } else {
      _trails.value = data
      _state.value = UIState(success = true)
    }
  }
}
