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

package com.ericafenyo.geotrails.data.settings

import com.ericafenyo.geotrails.model.Theme
import com.ericafenyo.libs.storage.PreferenceStorage as DataStorePreferenceStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

/**
 * Settings preference API for reading and writing user preferences including theme mode,
 * unit system, and notifications toggle.
 *
 * Backed by the app-wide DataStore-based [DataStorePreferenceStorage] in `core/datastore` —
 * no second DataStore or SharedPreferences instance is created.
 */
interface PreferenceStorage {
  /**
   * Persist the selected theme storage key.
   */
  suspend fun setSelectedTheme(storageKey: String)

  /**
   * Read the currently selected theme storage key (or `null` if none).
   */
  suspend fun getSelectedTheme(): String?

  /**
   * Observe the currently selected theme storage key. Emits the latest value whenever it changes.
   */
  val observableSelectedTheme: Flow<String>

  /**
   * Persist whether the user prefers metric units (true) or imperial units (false).
   */
  suspend fun setUnitIsMetric(isMetric: Boolean)

  /**
   * Observe the current unit system preference. Defaults to metric (true) if not set.
   */
  val observableUnitIsMetric: Flow<Boolean>

  /**
   * Persist whether push notifications are enabled.
   */
  suspend fun setNotificationsEnabled(enabled: Boolean)

  /**
   * Observe the current notifications enabled preference. Defaults to true if not set.
   */
  val observableNotificationsEnabled: Flow<Boolean>
}

class DataStorePreferenceStorageImpl(
  private val dataStore: DataStorePreferenceStorage,
) : PreferenceStorage {

  override suspend fun setSelectedTheme(storageKey: String) {
    dataStore.store(PREF_SELECTED_THEME, storageKey)
  }

  override suspend fun getSelectedTheme(): String? {
    return dataStore.retrieveString(PREF_SELECTED_THEME).firstOrNull()
  }

  override val observableSelectedTheme: Flow<String> =
    dataStore.retrieveString(PREF_SELECTED_THEME)
      .map { it ?: Theme.SYSTEM.storageKey }

  override suspend fun setUnitIsMetric(isMetric: Boolean) {
    dataStore.store(PREF_UNIT_IS_METRIC, isMetric)
  }

  override val observableUnitIsMetric: Flow<Boolean> =
    dataStore.retrieveBoolean(PREF_UNIT_IS_METRIC)
      .map { it ?: true }

  override suspend fun setNotificationsEnabled(enabled: Boolean) {
    dataStore.store(PREF_NOTIFICATIONS_ENABLED, enabled)
  }

  override val observableNotificationsEnabled: Flow<Boolean> =
    dataStore.retrieveBoolean(PREF_NOTIFICATIONS_ENABLED)
      .map { it ?: true }

  companion object {
    const val PREF_SELECTED_THEME = "pref_selected_theme"
    const val PREF_UNIT_IS_METRIC = "pref_unit_is_metric"
    const val PREF_NOTIFICATIONS_ENABLED = "pref_notifications_enabled"
  }
}
