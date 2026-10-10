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
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.ericafenyo.geotrails.domain.model.Difficulty
import com.ericafenyo.geotrails.domain.model.Difficulty.CHALLENGING
import com.ericafenyo.geotrails.domain.model.Difficulty.DIFFICULT
import com.ericafenyo.geotrails.domain.model.Difficulty.EASY
import com.ericafenyo.geotrails.domain.model.Difficulty.EXTREME
import com.ericafenyo.geotrails.domain.model.Difficulty.MODERATE

// ──────────────────────────────────────────────
// Light palette — neutral base + muted sage accent
// ──────────────────────────────────────────────

val LightColors = lightColorScheme(
  primary = Color(0xFF2C2C2C),
  onPrimary = Color(0xFFFFFFFF),
  primaryContainer = Color(0xFFE8E8E4),
  onPrimaryContainer = Color(0xFF1A1A1A),
  secondary = Color(0xFF7C8C6E),
  onSecondary = Color(0xFFFFFFFF),
  secondaryContainer = Color(0xFFE4EAD8),
  onSecondaryContainer = Color(0xFF1A2E12),
  tertiary = Color(0xFF6B6B6B),
  onTertiary = Color(0xFFFFFFFF),
  tertiaryContainer = Color(0xFFE8E8E4),
  onTertiaryContainer = Color(0xFF1A1A1A),
  background = Color(0xFFF6F5F1),
  onBackground = Color(0xFF1A1A1A),
  surface = Color(0xFFFFFFFF),
  onSurface = Color(0xFF1A1A1A),
  surfaceVariant = Color(0xFFF0F0EC),
  onSurfaceVariant = Color(0xFF6B6B6B),
  outline = Color(0xFFD4D4D0),
  outlineVariant = Color(0xFFE8E8E4),
  error = Color(0xFFC4553A),
  onError = Color(0xFFFFFFFF),
  errorContainer = Color(0xFFFDE8E1),
  onErrorContainer = Color(0xFF3D0E00),
  inverseSurface = Color(0xFF2C2C2C),
  inverseOnSurface = Color(0xFFF6F5F1),
  inversePrimary = Color(0xFFE8E8E4),
  scrim = Color(0xFF000000),
)

// ──────────────────────────────────────────────
// Dark palette
// ──────────────────────────────────────────────

val DarkColors = darkColorScheme(
  primary = Color(0xFFE8E8E4),
  onPrimary = Color(0xFF1A1A1A),
  primaryContainer = Color(0xFF3A3A38),
  onPrimaryContainer = Color(0xFFE8E8E4),
  secondary = Color(0xFFB0C4A0),
  onSecondary = Color(0xFF1A2E12),
  secondaryContainer = Color(0xFF3A4432),
  onSecondaryContainer = Color(0xFFE4EAD8),
  tertiary = Color(0xFF9A9A98),
  onTertiary = Color(0xFF1A1A1A),
  tertiaryContainer = Color(0xFF3A3A38),
  onTertiaryContainer = Color(0xFFE8E8E4),
  background = Color(0xFF131312),
  onBackground = Color(0xFFE4E4E2),
  surface = Color(0xFF1E1E1C),
  onSurface = Color(0xFFE4E4E2),
  surfaceVariant = Color(0xFF2A2A28),
  onSurfaceVariant = Color(0xFF9A9A98),
  outline = Color(0xFF3A3A38),
  outlineVariant = Color(0xFF2A2A28),
  error = Color(0xFFE8735C),
  onError = Color(0xFF3D0E00),
  errorContainer = Color(0xFF3D1F14),
  onErrorContainer = Color(0xFFFDE8E1),
  inverseSurface = Color(0xFFE4E4E2),
  inverseOnSurface = Color(0xFF1A1A1A),
  inversePrimary = Color(0xFF2C2C2C),
  scrim = Color(0xFF000000),
)

// ──────────────────────────────────────────────
// Difficulty level colors
// ──────────────────────────────────────────────

private val difficultyEasyLight = Color(0xFF3A7D44)
private val difficultyModerateLight = Color(0xFF3D6DB5)
private val difficultyChallengeLight = Color(0xFF7C5BBF)
private val difficultyDifficultLight = Color(0xFFA17A2B)
private val difficultyExtremeLight = Color(0xFFC4553A)

private val difficultyEasyDark = Color(0xFF7BC47F)
private val difficultyModerateDark = Color(0xFF8CB4E8)
private val difficultyChallengeDark = Color(0xFFB69DE8)
private val difficultyDifficultDark = Color(0xFFDEB96B)
private val difficultyExtremeDark = Color(0xFFE8735C)

@Composable
fun Difficulty.indicator(): Color {
  return when (this) {
    EASY -> if (isLight) difficultyEasyLight else difficultyEasyDark
    MODERATE -> if (isLight) difficultyModerateLight else difficultyModerateDark
    CHALLENGING -> if (isLight) difficultyChallengeLight else difficultyChallengeDark
    DIFFICULT -> if (isLight) difficultyDifficultLight else difficultyDifficultDark
    EXTREME -> if (isLight) difficultyExtremeLight else difficultyExtremeDark
  }
}

private val isLight: Boolean
  @Composable
  @ReadOnlyComposable
  get() = !isSystemInDarkTheme()

// ──────────────────────────────────────────────
// Extended colors (app-specific tokens)
// ──────────────────────────────────────────────

@Immutable
data class ExtendedColors(
  val surfaceContainer: Color,
  val success: Color,
  val onSuccess: Color,
  val successContainer: Color,
)

val LocalExtendedColors = staticCompositionLocalOf {
  ExtendedColors(
    surfaceContainer = Color.Unspecified,
    success = Color.Unspecified,
    onSuccess = Color.Unspecified,
    successContainer = Color.Unspecified,
  )
}

object Alpha {
  const val high: Float = 0.87f
  const val medium: Float = 0.60f
  const val disabled: Float = 0.38f
}
