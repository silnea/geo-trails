package com.ericafenyo.geotrails.presentation.shared.util

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.space(
  size: Dp
): Modifier = this.then(Modifier.padding(size))

fun Modifier.space(
  horizontal: Dp = 0.dp,
  vertical: Dp = 0.dp
): Modifier = this.then(
  Modifier.padding(
    horizontal = horizontal,
    vertical = vertical
  )
)

fun Modifier.space(
  top: Dp = 0.dp,
  end: Dp = 0.dp,
  bottom: Dp = 0.dp,
  start: Dp = 0.dp,
): Modifier = this.then(
  Modifier.padding(
    top = top,
    end = end,
    bottom = bottom,
    start = start,
  )
)
