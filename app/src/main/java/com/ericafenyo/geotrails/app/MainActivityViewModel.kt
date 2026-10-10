/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2020 Eric Afenyo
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

package com.ericafenyo.geotrails.app

import android.net.Uri
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ericafenyo.geotrails.domain.base.legacy.Result
import com.ericafenyo.geotrails.domain.interactor.settings.ObserveThemeInteractor
import com.ericafenyo.geotrails.domain.interactor.settings.SetThemeUseCase
import com.ericafenyo.geotrails.domain.model.Theme
import com.ericafenyo.geotrails.domain.model.UserAuthenticationStatus
import com.ericafenyo.geotrails.app.theme.ThemeDelegate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainActivityViewModel constructor(
  private val themeDelegate: ThemeDelegate,
  private val switchTheme: SetThemeUseCase,
  private val userAuthenticationStatus: UserAuthenticationStatus,
  observeTheme: ObserveThemeInteractor,
) : ViewModel(), ThemeDelegate by themeDelegate {

  private val _isLoggedIn = MutableStateFlow(false)
  val isLoggedIn = _isLoggedIn.asStateFlow()

  val currentUserImageUri = MutableLiveData<Uri>()

  /**
   * The user's currently-selected [Theme]. Defaults to [Theme.SYSTEM] until the first
   * persisted value is observed.
   */
  val themeMode: StateFlow<Theme> = observeTheme(Unit)
    .map { result ->
      when (result) {
        is Result.Success -> result.data
        else -> Theme.SYSTEM
      }
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = Theme.SYSTEM,
    )

  fun isUserLoggedIn(): Flow<Boolean> = flow {
    emit(userAuthenticationStatus.isLoggedIn())
  }

  fun setTheme(theme: Theme) {
    viewModelScope.launch {
      switchTheme(theme)
    }
  }
}
