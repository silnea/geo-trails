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

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.ericafenyo.geotrails.presentation.shared.ui.icons.Icons
import com.ericafenyo.geotrails.domain.model.CredentialsManager
import com.ericafenyo.geotrails.domain.model.Settings
import com.ericafenyo.geotrails.presentation.shared.ui.components.inputs.TextField
import com.ericafenyo.geotrails.presentation.shared.ui.theme.AppTheme
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import timber.log.Timber

@Composable
fun ProfileContent(
  navigateToLogin: () -> Unit,
  onLogout: () -> Unit,
  navigateToSettings: () -> Unit,
) {
  val viewModel: ProfileViewModel = koinViewModel()
  val state = viewModel.state.collectAsState(initial = ProfileViewState.Default)
  Profile(
    state = state.value,
    dispatch = viewModel::dispatch,
    navigateToLogin = navigateToLogin,
    onLogout = onLogout,
    navigateToSettings = navigateToSettings,
  )
}

@Composable
internal fun Profile(
  state: ProfileViewState,
  dispatch: (ProfileAction) -> Unit,
  navigateToLogin: () -> Unit,
  onLogout: () -> Unit,
  navigateToSettings: () -> Unit,
) {
  val credentialsManager: CredentialsManager = koinInject()
  val coroutineScope = rememberCoroutineScope()

  val settings = state.settings

  var showCaloriesDialog by remember { mutableStateOf(false) }
  var showDistanceDialog by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .background(MaterialTheme.colorScheme.background)
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 8.dp)
  ) {
    Spacer(modifier = Modifier.height(16.dp))

    // User header section
    UserHeader(
      totalTrails = state.totalTrails,
      totalDistance = state.totalDistance,
      totalCalories = state.totalCalories,
    )

    Spacer(modifier = Modifier.height(16.dp))
    ThemeModeRow(
      selected = state.themeMode,
      onSelect = { theme -> dispatch(ProfileAction.SetThemeMode(theme)) },
    )
    Spacer(modifier = Modifier.height(16.dp))
    FitnessGoals(
      calories = settings.quests.calories.target,
      distance = settings.quests.distance.target,
      changeCalories = { showCaloriesDialog = true },
      changeDistance = { showDistanceDialog = true },
    )

    Spacer(modifier = Modifier.height(16.dp))

    Button(onClick = { navigateToLogin() }) {
      Text(text = "Login")
    }

    Button(onClick = {
      coroutineScope.launch {
        credentialsManager.clearCredentials()
        onLogout()
      }
    }) {
      Text(text = "Logout")
    }

    TextButton(onClick = navigateToSettings) {
      Text(text = "Settings")
    }

    Spacer(modifier = Modifier.height(16.dp))

    if (showCaloriesDialog) {
      NumberPickerModel(
        title = "Calories per day",
        suffixText = "kcal",
        initialValue = settings.quests.calories.target,
        onDismiss = { showCaloriesDialog = false },
        onAction = { caloriesTarget ->
          Timber.d("THis : $caloriesTarget")
          val action = ProfileAction.UpdateSettings(
            Settings.Builder(settings).apply {
              calories = settings.quests.calories.copy(target = caloriesTarget.toInt())
            }.build()
          )
          dispatch(action)
        },
      )
    }

    if (showDistanceDialog) {
      NumberPickerModel(
        title = "Distance per day",
        suffixText = "km",
        initialValue = settings.quests.distance.target,
        onDismiss = { showDistanceDialog = false },
        onAction = { distanceTarget ->
          val builder = Settings.Builder(settings)
          builder.distance = settings.quests.distance.copy(target = distanceTarget.toDouble())
          val action = ProfileAction.UpdateSettings(builder.build())
          dispatch(action)
        },
      )
    }
  }
}

@Composable
private fun UserHeader(
  totalTrails: Int,
  totalDistance: Double,
  totalCalories: Int,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Circular avatar placeholder
    Box(
      modifier = Modifier
        .size(80.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.primaryContainer),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        painter = Icons.User,
        contentDescription = null,
        modifier = Modifier.size(40.dp),
        tint = MaterialTheme.colorScheme.onPrimaryContainer,
      )
    }

    Text(
      text = "User",
      style = MaterialTheme.typography.titleLarge,
    )

    // Stats row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
      StatChip(
        label = "Trails",
        value = "$totalTrails",
        modifier = Modifier.weight(1f),
      )
      StatChip(
        label = "km",
        value = String.format("%.1f", totalDistance / 1000.0),
        modifier = Modifier.weight(1f),
      )
      StatChip(
        label = "kcal",
        value = "$totalCalories",
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun StatChip(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun NumberPickerModel(
  title: String,
  suffixText: String,
  initialValue: Number,
  onAction: (Number) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var inputValue by remember { mutableStateOf("$initialValue") }

  Dialog(onDismissRequest = onDismiss) {
    Column(
      modifier = modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.medium)
        .background(MaterialTheme.colorScheme.surface)
        .padding(16.dp)
    ) {

      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium
      )

      Spacer(modifier = Modifier.height(16.dp))

      TextField(
        value = inputValue,
        onChange = { value -> inputValue = value },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        trailingIcon = { Text(text = suffixText) }
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .offset(x = 8.dp, y = 16.dp),
        horizontalArrangement = Arrangement.End
      ) {

        TextButton(
          onClick = { onDismiss.invoke() },
        ) {
          Text(text = "Cancel")
        }

        TextButton(
          onClick = { onAction.invoke(inputValue.toDouble()).also { onDismiss() } }
        ) {
          Text(text = "Save")
        }
      }
    }
  }
}

@Preview
@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
fun ProfilePreview() {
  AppTheme {
    NumberPickerModel(
      initialValue = 500,
      onDismiss = {},
      onAction = {},
      title = "Calories per day",
      suffixText = "kcal"
    )
  }
}
