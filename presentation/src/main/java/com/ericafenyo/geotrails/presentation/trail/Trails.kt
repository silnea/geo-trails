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

package com.ericafenyo.geotrails.presentation.trail

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ericafenyo.geotrails.domain.model.Trail
import org.koin.compose.viewmodel.koinViewModel
import com.ericafenyo.geotrails.presentation.shared.ui.components.LoadingState
import com.ericafenyo.geotrails.presentation.trail.TrailUiState.Loading
import com.ericafenyo.geotrails.presentation.trail.TrailUiState.Success
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun TrailsContent(
  modifier: Modifier = Modifier,
  navigateToDetails: (String) -> Unit,
  viewModel: TrailViewModel = koinViewModel()
) {
  Trails(modifier, navigateToDetails, viewModel)
}

@Composable
fun Trails(
  modifier: Modifier,
  navigateToDetails: (String) -> Unit,
  viewModel: TrailViewModel
) {
  val state by viewModel.state.collectAsState()
  val context = LocalContext.current

  Scaffold(
    modifier = modifier
      .padding(horizontal = 8.dp),
    topBar = {
      val titleStyle = MaterialTheme.typography.titleLarge
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background
        ),
        title = {
          Text(
            text = "Trails",
            style = titleStyle,
          )
        }
      )
    }
  ) { paddingValues ->
    val isLoading = state is Loading

    AnimatedContent(targetState = isLoading, label = "") { targetEmpty ->
      if (targetEmpty) {
        LoadingState()
      } else {
        when (state) {
          is Success -> {
            val trails = (state as Success).trails
            if (trails.isEmpty()) {
              EmptyTrailsState()
            } else {
              LazyColumn(
                contentPadding = paddingValues,
                modifier = Modifier.fillMaxWidth()
              ) {
                items(trails, key = { it.id }) { trail ->
                  TrailListItem(
                    trail = trail,
                    modifier = Modifier.padding(vertical = 4.dp),
                    onClick = { navigateToDetails(trail.id) },
                  )
                }
              }
            }
          }

          is TrailUiState.Empty -> EmptyTrailsState()

          else -> {}
        }
      }
    }
  }
}

@Composable
private fun TrailListItem(
  trail: Trail,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy").withZone(ZoneId.systemDefault())
    .withZone(ZoneId.systemDefault())

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
    ) {
      Text(
        text = trail.title.ifBlank { "Untitled Trail" },
        style = MaterialTheme.typography.titleMedium,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        // TODO: stub until trail stats (distance, duration) have a source. Trail is metadata-only.
        val distance = 0.0
        val duration = 0L
        val distanceText = if (distance >= 1000) {
          "%.1f km".format(distance / 1000)
        } else {
          "%.0f m".format(distance)
        }
        val h = duration / 3600
        val m = (duration % 3600) / 60
        val durationText = if (h > 0) "${h}h ${m}m" else "${m}m"

        Text(text = distanceText, style = MaterialTheme.typography.bodyMedium)
        Text(text = durationText, style = MaterialTheme.typography.bodyMedium)
        trail.transportMode?.let { mode ->
          Text(
            text = mode.name.lowercase().replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.bodyMedium,
          )
        }
        Text(
          text = runCatching { dateFormatter.format(Instant.parse(trail.startTime)) }.getOrDefault(trail.startTime),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun EmptyTrailsState(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = "No trails yet",
      style = MaterialTheme.typography.titleMedium,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = "Start tracking to record your first trail",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

