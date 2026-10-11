/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2026 Eric Afenyo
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

package com.ericafenyo.geotrails.presentation.tracking

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ericafenyo.geotrails.presentation.R
import com.ericafenyo.geotrails.presentation.shared.ui.icons.Icons
import com.ericafenyo.geotrails.presentation.shared.ui.theme.AppTheme
import kotlinx.coroutines.launch

private const val HOLD_TO_FINISH_MILLIS = 1_200

/**
 * The tracking screen's action row: one large round primary button that reads Start, Pause or
 * Resume, with smaller round secondary buttons beside it.
 *
 * While locked, only the unlock button is active so a pocket tap cannot pause or finish a trail.
 */
@Composable
fun TrackingControls(
  trackerState: TrackingState,
  isLocked: Boolean,
  dispatch: (TrackingScreenAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    when (trackerState) {
      TrackingState.IDLE -> PrimaryButton(
        painter = Icons.Play,
        label = stringResource(R.string.tracking_action_start),
        contentDescription = stringResource(R.string.map_a11y_start_trail),
        onClick = { dispatch(TrackingScreenAction.START) },
      )

      TrackingState.ONGOING -> {
        SecondaryButton(
          painter = if (isLocked) Icons.LockOpen else Icons.Lock,
          contentDescription = stringResource(
            if (isLocked) R.string.tracking_a11y_unlock else R.string.tracking_a11y_lock
          ),
          onClick = { dispatch(TrackingScreenAction.TOGGLE_LOCK) },
        )
        PrimaryButton(
          painter = Icons.Pause,
          label = stringResource(R.string.tracking_action_pause),
          enabled = !isLocked,
          onClick = { dispatch(TrackingScreenAction.PAUSE) },
        )
        SecondaryButton(
          painter = Icons.Camera,
          contentDescription = stringResource(R.string.tracking_a11y_take_photo),
          enabled = !isLocked,
          onClick = { dispatch(TrackingScreenAction.OPEN_CAMERA) },
        )
      }

      TrackingState.PAUSE -> {
        HoldToFinishButton(onFinish = { dispatch(TrackingScreenAction.STOP) })
        PrimaryButton(
          painter = Icons.Play,
          label = stringResource(R.string.tracking_action_resume),
          onClick = { dispatch(TrackingScreenAction.RESUME) },
        )
        // Balances the finish button so Resume stays centred.
        Spacer(Modifier.size(72.dp))
      }
    }
  }
}

@Composable
private fun PrimaryButton(
  painter: Painter,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  contentDescription: String = label,
  enabled: Boolean = true,
) {
  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = CircleShape,
    color = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.4f),
    contentColor = MaterialTheme.colorScheme.onPrimary,
    shadowElevation = 8.dp,
    modifier = modifier
      .size(104.dp)
      .border(6.dp, MaterialTheme.colorScheme.surface, CircleShape)
      .semantics { this.contentDescription = contentDescription },
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Icon(painter = painter, contentDescription = null, modifier = Modifier.size(28.dp))
      Text(
        text = label.uppercase(),
        fontSize = 13.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp,
      )
    }
  }
}

@Composable
private fun SecondaryButton(
  painter: Painter,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  size: Dp = 60.dp,
  enabled: Boolean = true,
) {
  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = CircleShape,
    color = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f),
    shadowElevation = 4.dp,
    modifier = modifier.size(size),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(painter = painter, contentDescription = contentDescription, modifier = Modifier.size(24.dp))
    }
  }
}

/**
 * Finishing ends the trail, so it needs a deliberate press: a ring fills while the button is held
 * and the trail only finishes when the ring closes. Releasing early cancels.
 */
@Composable
private fun HoldToFinishButton(onFinish: () -> Unit, modifier: Modifier = Modifier) {
  val progress = remember { Animatable(0f) }
  val scope = rememberCoroutineScope()
  val haptics = LocalHapticFeedback.current
  val ringColor = MaterialTheme.colorScheme.error
  val trackColor = MaterialTheme.colorScheme.errorContainer
  val description = stringResource(R.string.tracking_a11y_hold_to_finish)

  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = 4.dp,
      modifier = Modifier
        .size(72.dp)
        .semantics {
          role = Role.Button
          contentDescription = description
          // Screen readers cannot press and hold, so a plain activation finishes.
          onClick { onFinish(); true }
        }
        .pointerInput(Unit) {
          detectTapGestures(
            onPress = {
              val hold = scope.launch {
                progress.animateTo(1f, tween(HOLD_TO_FINISH_MILLIS, easing = LinearEasing))
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onFinish()
              }
              tryAwaitRelease()
              if (progress.value < 1f) {
                hold.cancel()
                scope.launch { progress.animateTo(0f, tween(200)) }
              }
            },
          )
        },
    ) {
      Box(contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
          val stroke = 4.dp.toPx()
          val inset = stroke / 2
          val arcSize = Size(size.width - stroke, size.height - stroke)
          drawArc(trackColor, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
          drawArc(
            color = ringColor,
            startAngle = -90f,
            sweepAngle = 360f * progress.value,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(stroke, cap = StrokeCap.Round),
          )
        }
        Icon(
          painter = Icons.Stop,
          contentDescription = null,
          tint = ringColor,
          modifier = Modifier.size(24.dp),
        )
      }
    }
    Text(
      text = stringResource(R.string.tracking_action_hold_to_finish),
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Preview(showBackground = true, backgroundColor = 0xFFF1F2EF)
@Composable
private fun TrackingControlsPreview() {
  AppTheme(useDarkTheme = false) {
    Column(
      verticalArrangement = Arrangement.spacedBy(32.dp),
      modifier = Modifier.padding(vertical = 24.dp),
    ) {
      TrackingControls(TrackingState.IDLE, isLocked = false, dispatch = {})
      TrackingControls(TrackingState.ONGOING, isLocked = false, dispatch = {})
      TrackingControls(TrackingState.ONGOING, isLocked = true, dispatch = {})
      TrackingControls(TrackingState.PAUSE, isLocked = false, dispatch = {})
    }
  }
}
