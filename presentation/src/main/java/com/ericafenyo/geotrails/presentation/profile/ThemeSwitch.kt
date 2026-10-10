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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import com.ericafenyo.geotrails.presentation.R.string
import com.ericafenyo.geotrails.presentation.shared.ui.icons.Icons
import com.ericafenyo.geotrails.domain.model.Theme

/**
 * Clickable settings row that shows the user's current theme mode. Tapping the row opens
 * a radio-button dialog that lets the user choose between System default, Light, and Dark.
 */
@Composable
fun ThemeModeRow(
  selected: Theme,
  onSelect: (Theme) -> Unit,
) {
  var showDialog by remember { mutableStateOf(false) }

  Card(
    modifier = Modifier.fillMaxWidth(),
    onClick = { showDialog = true },
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    ConstraintLayout(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
      val (iconRef, labelRef, valueRef) = createRefs()

      Icon(
        painter = Icons.BrightnessMedium,
        contentDescription = null,
        modifier = Modifier.constrainAs(iconRef) {
          top.linkTo(parent.top)
          start.linkTo(parent.start)
          bottom.linkTo(parent.bottom)
        },
      )

      Text(
        text = stringResource(id = string.profile_label_theme_mode),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.constrainAs(labelRef) {
          top.linkTo(parent.top)
          start.linkTo(iconRef.end, 16.dp)
          bottom.linkTo(parent.bottom)
        },
      )

      Text(
        text = stringResource(id = selected.labelRes()),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.constrainAs(valueRef) {
          top.linkTo(parent.top)
          end.linkTo(parent.end)
          bottom.linkTo(parent.bottom)
        },
      )
    }
  }

  if (showDialog) {
    ThemeModeDialog(
      selected = selected,
      onSelect = { theme ->
        onSelect(theme)
        showDialog = false
      },
      onDismiss = { showDialog = false },
    )
  }
}

@Composable
private fun ThemeModeDialog(
  selected: Theme,
  onSelect: (Theme) -> Unit,
  onDismiss: () -> Unit,
) {
  val options = listOf(Theme.SYSTEM, Theme.LIGHT, Theme.DARK)
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = stringResource(id = string.profile_label_theme_mode)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { option ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .selectable(
                selected = (option == selected),
                onClick = { onSelect(option) },
                role = Role.RadioButton,
              )
              .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = (option == selected),
              onClick = null,
            )
            Spacer(modifier = Modifier.height(0.dp).padding(horizontal = 6.dp))
            Text(
              text = stringResource(id = option.labelRes()),
              style = MaterialTheme.typography.bodyLarge,
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(id = string.profile_theme_mode_dismiss))
      }
    },
  )
}

private fun Theme.labelRes(): Int = when (this) {
  Theme.SYSTEM -> string.profile_theme_mode_system
  Theme.LIGHT -> string.profile_theme_mode_light
  Theme.DARK -> string.profile_theme_mode_dark
}
