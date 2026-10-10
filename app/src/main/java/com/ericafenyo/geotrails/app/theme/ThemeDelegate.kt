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

package com.ericafenyo.geotrails.app.theme

import androidx.lifecycle.LiveData
import androidx.lifecycle.liveData
import com.ericafenyo.geotrails.domain.base.legacy.Result.Success
import com.ericafenyo.geotrails.domain.interactor.settings.GetThemeInteractor
import com.ericafenyo.geotrails.domain.interactor.settings.ObserveThemeInteractor
import com.ericafenyo.geotrails.domain.model.Theme
import com.ericafenyo.geotrails.domain.base.legacy.successOr
import kotlinx.coroutines.runBlocking

interface ThemeDelegate {
  /**
   * Allow observing theme updates
   */
  val theme: LiveData<Theme>

  /**
   * Allow accessing the current theme synchronously
   */
  val currentTheme: Theme
}

class ApplicationThemeDelegate constructor(
  private val getTheme: GetThemeInteractor,
  private val observeTheme: ObserveThemeInteractor
) : ThemeDelegate {
  override val theme: LiveData<Theme> = liveData {
    observeTheme(Unit).collect {
      emit(it.successOr(Theme.LIGHT))
    }
  }
  override val currentTheme: Theme
    get() = runBlocking {
      getTheme(Unit).let {
        if (it is Success) it.data else Theme.LIGHT
      }
    }
}
