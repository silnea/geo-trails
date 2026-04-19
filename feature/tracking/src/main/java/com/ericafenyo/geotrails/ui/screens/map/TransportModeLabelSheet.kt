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

package com.ericafenyo.geotrails.ui.screens.map

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ericafenyo.geotrails.model.TransportMode

private val transportModeLabels = mapOf(
  TransportMode.STILL to "Still",
  TransportMode.WALK to "Walk",
  TransportMode.BIKE to "Bike",
  TransportMode.CAR to "Car",
  TransportMode.BUS to "Bus",
  TransportMode.METRO to "Metro",
  TransportMode.TRAIN to "Train",
)

/**
 * Bottom sheet shown after a trip is stopped.
 * The user selects their transport mode to label the trip for ML training.
 */
@Composable
fun TransportModeLabelSheet(
  tripId: String,
  onLabel: (tripId: String, mode: TransportMode) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp)
        .padding(bottom = 32.dp)
    ) {
      Text(
        text = "How did you travel?",
        style = MaterialTheme.typography.titleLarge,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "Label this trip to help train the transport mode classifier.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(16.dp))

      TransportMode.entries.forEach { mode ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onLabel(tripId, mode) }
            .padding(vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = transportModeEmoji(mode),
            style = MaterialTheme.typography.titleMedium,
          )
          Spacer(modifier = Modifier.width(16.dp))
          Text(
            text = transportModeLabels[mode] ?: mode.name,
            style = MaterialTheme.typography.bodyLarge,
          )
        }
      }
    }
  }
}

private fun transportModeEmoji(mode: TransportMode): String = when (mode) {
  TransportMode.STILL -> "🧍"
  TransportMode.WALK -> "🚶"
  TransportMode.BIKE -> "🚲"
  TransportMode.CAR -> "🚗"
  TransportMode.BUS -> "🚌"
  TransportMode.METRO -> "🚇"
  TransportMode.TRAIN -> "🚆"
}
