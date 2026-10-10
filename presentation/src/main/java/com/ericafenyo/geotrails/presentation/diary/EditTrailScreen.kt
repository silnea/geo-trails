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

package com.ericafenyo.geotrails.presentation.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ericafenyo.geotrails.presentation.shared.ui.icons.Icons
import com.ericafenyo.geotrails.presentation.shared.ui.components.LoadingState
import com.ericafenyo.geotrails.presentation.shared.ui.components.inputs.TextField
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun EditTrailContent(
  onSaveComplete: () -> Unit,
  onBackPressed: () -> Unit,
  viewModel: EditTrailViewModel = koinViewModel(),
) {
  val state by viewModel.state.collectAsState()

  LaunchedEffect(Unit) {
    viewModel.navigationEvent.collect { event ->
      when (event) {
        EditTrailNavigationEvent.SaveComplete -> onSaveComplete()
      }
    }
  }

  EditTrailScreen(
    state = state,
    dispatch = viewModel::dispatch,
    onBackPressed = onBackPressed,
  )
}

@Composable
internal fun EditTrailScreen(
  state: EditTrailUiState,
  dispatch: (EditTrailAction) -> Unit,
  onBackPressed: () -> Unit,
) {
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(text = "Save Trail") },
        navigationIcon = {
          IconButton(onClick = onBackPressed) {
            Icon(painter = Icons.ArrowLeft, contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface
        )
      )
    }
  ) { padding ->
    if (!state.isLoaded) {
      LoadingState()
      return@Scaffold
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .padding(horizontal = 16.dp)
        .verticalScroll(rememberScrollState())
    ) {
      Spacer(modifier = Modifier.height(8.dp))

      // Transport mode chip (read-only)
      state.transportMode?.let { mode ->
        AssistChip(
          onClick = {},
          label = { Text(text = mode.name) },
        )
        Spacer(modifier = Modifier.height(16.dp))
      }

      // Title field
      TextField(
        value = state.title,
        label = "Title",
        onChange = { dispatch(EditTrailAction.UpdateTitle(it)) },
      )

      Spacer(modifier = Modifier.height(12.dp))

      // Description field (multiline)
      TextField(
        value = state.description,
        label = "Description",
        singleLine = false,
        onChange = { dispatch(EditTrailAction.UpdateDescription(it)) },
        modifier = Modifier.height(120.dp),
      )

      Spacer(modifier = Modifier.height(24.dp))

      // Stats row
      Text(
        text = "Trip Stats",
        style = MaterialTheme.typography.titleMedium,
      )
      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        StatItem(label = "Distance", value = state.formattedDistance)
        StatItem(label = "Duration", value = state.formattedDuration)
        StatItem(label = "Avg Speed", value = state.formattedSpeed)
      }

      Spacer(modifier = Modifier.height(32.dp))

      // Save button
      Button(
        onClick = { dispatch(EditTrailAction.Save) },
        modifier = Modifier.fillMaxWidth(),
        enabled = !state.isSaving,
      ) {
        if (state.isSaving) {
          CircularProgressIndicator(
            modifier = Modifier.padding(end = 8.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        }
        Text(text = if (state.isSaving) "Saving..." else "Save Trail")
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun StatItem(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
