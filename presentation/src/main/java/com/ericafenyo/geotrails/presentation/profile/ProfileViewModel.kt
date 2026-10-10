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

package com.ericafenyo.geotrails.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ericafenyo.geotrails.domain.base.legacy.Result
import com.ericafenyo.geotrails.domain.interactor.settings.ObserveThemeInteractor
import com.ericafenyo.geotrails.domain.interactor.settings.SetThemeUseCase
import com.ericafenyo.geotrails.domain.interactor.settings.ObserveSettingsInteractor
import com.ericafenyo.geotrails.domain.interactor.settings.UpdateSettingsInteractor
import com.ericafenyo.geotrails.domain.interactor.trail.GetTrailStatsInteractor
import com.ericafenyo.geotrails.domain.model.Settings
import com.ericafenyo.geotrails.domain.model.Theme
import com.ericafenyo.geotrails.domain.base.getOrThrow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import timber.log.Timber

class ProfileViewModel constructor(
  private val observeTheme: ObserveThemeInteractor,
  private val setTheme: SetThemeUseCase,
  private val settingsInteractor: ObserveSettingsInteractor,
  private val updateSettingsInteractor: UpdateSettingsInteractor,
  private val getTrailStats: GetTrailStatsInteractor,
) : ViewModel() {
  private val _isLoading = MutableStateFlow(false)
  private val _trailStats = MutableStateFlow(Triple(0, 0.0, 0))

  private val themeFlow: Flow<Theme> = observeTheme(Unit)
    .map { result ->
      when (result) {
        is Result.Success -> result.data
        else -> Theme.SYSTEM
      }
    }
    .distinctUntilChanged()

  val state: Flow<ProfileViewState> = combine(
    _isLoading,
    settingsInteractor.asFlow().distinctUntilChanged(),
    themeFlow,
    _trailStats,
  ) { isLoading, settings, themeMode, (totalTrails, totalDistance, totalCalories) ->
    ProfileViewState(
      isLoading = isLoading,
      settings = settings,
      themeMode = themeMode,
      totalTrails = totalTrails,
      totalDistance = totalDistance,
      totalCalories = totalCalories,
    )
  }

  init {
    settingsInteractor.invoke(Unit)

    viewModelScope.launch {
      delay(2000)
      _isLoading.value = true
    }

    viewModelScope.launch {
      runCatching {
        val stats = getTrailStats().getOrThrow()
        val totalTrails = stats.totalTrails
        val totalDistance = stats.totalDistance
        val totalCalories = stats.totalCalories
        Timber.d("Trail stats: trails=$totalTrails, distance=$totalDistance, calories=$totalCalories")
        _trailStats.value = Triple(totalTrails, totalDistance, totalCalories)
      }.onFailure { error ->
        Timber.e(error, "Failed to load trail stats")
      }
    }
  }

  fun dispatch(action: ProfileAction) {
    when (action) {
      is ProfileAction.UpdateSettings -> updateSettings(action.settings)
      is ProfileAction.SetThemeMode -> setThemeMode(action.theme)
    }
  }

  fun setThemeMode(theme: Theme) {
    viewModelScope.launch {
      setTheme(theme)
    }
  }

  fun updateSettings(settings: Settings) {
    Timber.d("Updating settings: $settings")
    viewModelScope.launch {
      updateSettingsInteractor(settings)
    }
  }
}
