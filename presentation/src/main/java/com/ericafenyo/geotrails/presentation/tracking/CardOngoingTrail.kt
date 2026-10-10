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

import  androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ericafenyo.geotrails.presentation.R.string
import com.ericafenyo.geotrails.presentation.shared.ui.icons.Icons
import com.ericafenyo.geotrails.domain.model.Distance
import com.ericafenyo.geotrails.domain.model.Energy
import com.ericafenyo.geotrails.presentation.shared.ui.theme.AppTheme
import com.ericafenyo.geotrails.presentation.tracking.TrackingState.IDLE
import com.ericafenyo.geotrails.presentation.tracking.TrackingState.ONGOING
import com.ericafenyo.geotrails.presentation.tracking.TrackingState.PAUSE

@Composable
fun CardOngoingTrail(
  modifier: Modifier = Modifier,
  time: String = "01 : 20 : 05",
  distance: Distance = Distance.kilometers(24.0),
  energy: Energy = Energy.calories(1050.0),
  trackerState: TrackingState,
  // M-2: TrackingScreenAction replaces the old (now-deleted) TrackerAction UI type
  dispatch: (action: TrackingScreenAction) -> Unit,
) {
  Card(
    elevation = CardDefaults.elevatedCardElevation(),
    colors = CardDefaults.elevatedCardColors(
      containerColor = MaterialTheme.colorScheme.surface
    ),
    modifier = modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.large)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = time,
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onSurface
      )
      Text(
        text = "${distance.kilometers} km - ${energy.calories} cal",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(bottom = 24.dp)
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
      ) {
        LockButton { dispatch(TrackingScreenAction.TOGGLE_LOCK) }
        when (trackerState) {
          IDLE -> StartButton { dispatch(TrackingScreenAction.START) }
          ONGOING -> PauseButton { dispatch(TrackingScreenAction.PAUSE) }
          PAUSE -> {
            StartButton { dispatch(TrackingScreenAction.RESUME) }
            StopButton { dispatch(TrackingScreenAction.STOP) }
          }
        }
        CameraButton { dispatch(TrackingScreenAction.OPEN_CAMERA) }
      }
    }
  }
}

@Composable
private fun StartButton(onClick: () -> Unit) {
  FloatingActionButton(
    onClick = onClick,
    shape = CircleShape,
    containerColor = MaterialTheme.colorScheme.primary,
    modifier = Modifier.size(80.dp),
    elevation = FloatingActionButtonDefaults.bottomAppBarFabElevation()
  ) {
    Icon(
      painter = Icons.Play,
      contentDescription = stringResource(id = string.map_a11y_start_trail),
      tint = MaterialTheme.colorScheme.onPrimary,
      modifier = Modifier.size(34.dp),
    )
  }
}

@Composable
private fun StopButton(onClick: () -> Unit) {
  FloatingActionButton(
    onClick = onClick,
    shape = CircleShape,
    containerColor = MaterialTheme.colorScheme.errorContainer,
    modifier = Modifier.size(80.dp),
    elevation = FloatingActionButtonDefaults.bottomAppBarFabElevation()
  ) {
    Icon(
      painter = Icons.Stop,
      contentDescription = stringResource(id = string.map_a11y_start_trail),
      tint = MaterialTheme.colorScheme.onErrorContainer,
      modifier = Modifier.size(34.dp),
    )
  }
}

@Composable
private fun PauseButton(onClick: () -> Unit) {
  FloatingActionButton(
    onClick = onClick,
    shape = CircleShape,
    containerColor = MaterialTheme.colorScheme.primary,
    modifier = Modifier.size(80.dp),
    elevation = FloatingActionButtonDefaults.bottomAppBarFabElevation()
  ) {
    Icon(
      painter = Icons.Pause,
      contentDescription = stringResource(id = string.map_a11y_start_trail),
      tint = MaterialTheme.colorScheme.onPrimary,
      modifier = Modifier.size(34.dp),
    )
  }
}

@Composable
private fun CameraButton(onClick: () -> Unit) {
  FloatingActionButton(
    onClick = onClick,
    shape = CircleShape,
    containerColor = MaterialTheme.colorScheme.secondaryContainer,
    modifier = Modifier.size(48.dp),
    elevation = FloatingActionButtonDefaults.bottomAppBarFabElevation()
  ) {
    Icon(
      painter = Icons.Camera,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSecondaryContainer,
    )
  }
}

@Composable
private fun LockButton(onClick: () -> Unit) {
  FloatingActionButton(
    onClick = onClick,
    shape = CircleShape,
    containerColor = MaterialTheme.colorScheme.secondaryContainer,
    modifier = Modifier.size(48.dp),
    elevation = FloatingActionButtonDefaults.bottomAppBarFabElevation()
  ) {
    Icon(
      painter = Icons.Lock,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSecondaryContainer,
    )
  }
}

@Preview
@Composable
private fun CardOngoingTrailPreview() {
  AppTheme(useDarkTheme = false) {
    Box {
      CardOngoingTrail(
        modifier = Modifier,
        time = "01 : 20 : 05",
        distance = Distance.kilometers(24.0),
        energy = Energy.calories(1050.0),
        trackerState = TrackingState.ONGOING,
        dispatch = {}
      )
    }
  }
}
