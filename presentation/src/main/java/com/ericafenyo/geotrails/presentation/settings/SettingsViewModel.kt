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

package com.ericafenyo.geotrails.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ericafenyo.geotrails.domain.repository.PreferenceStorage
import com.ericafenyo.geotrails.domain.model.CredentialsManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber

class SettingsViewModel(
  private val preferenceStorage: PreferenceStorage,
  private val credentialsManager: CredentialsManager,
) : ViewModel() {

  val unitIsMetric: StateFlow<Boolean> = preferenceStorage.observableUnitIsMetric
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = true,
    )

  val notificationsEnabled: StateFlow<Boolean> = preferenceStorage.observableNotificationsEnabled
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = true,
    )

  fun setUnitSystem(isMetric: Boolean) {
    viewModelScope.launch {
      Timber.d("Setting unit system: isMetric=$isMetric")
      preferenceStorage.setUnitIsMetric(isMetric)
    }
  }

  fun setNotifications(enabled: Boolean) {
    viewModelScope.launch {
      Timber.d("Setting notifications enabled: $enabled")
      preferenceStorage.setNotificationsEnabled(enabled)
    }
  }

  fun signOut(onComplete: () -> Unit) {
    viewModelScope.launch {
      runCatching {
        credentialsManager.clearCredentials()
        Timber.d("Credentials cleared — signing out")
      }.onFailure { error ->
        Timber.e(error, "Failed to clear credentials during sign out")
      }
      onComplete()
    }
  }
}
