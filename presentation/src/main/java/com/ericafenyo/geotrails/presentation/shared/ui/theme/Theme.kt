/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2023 Eric Afenyo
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

package com.ericafenyo.geotrails.presentation.shared.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

@Composable
fun AppTheme(
  useDarkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit
) {
  val extendedColors = if (useDarkTheme) {
    ExtendedColors(
      surfaceContainer = Color(0xFF252523),
      success = Color(0xFF7BC47F),
      onSuccess = Color(0xFF0A2E0E),
      successContainer = Color(0xFF1A3D1E),
    )
  } else {
    ExtendedColors(
      surfaceContainer = Color(0xFFF0F0EC),
      success = Color(0xFF3A7D44),
      onSuccess = Color(0xFFFFFFFF),
      successContainer = Color(0xFFD8F0DA),
    )
  }

  CompositionLocalProvider(
    LocalExtendedColors provides extendedColors
  ) {
    MaterialTheme(
      colorScheme = if (useDarkTheme) DarkColors else LightColors,
      shapes = AppShapes,
      content = content
    )
  }
}

val MaterialTheme.extendedColors: ExtendedColors
  @Composable
  get() = LocalExtendedColors.current
