package com.ericafenyo.geotrails.presentation.shared.ui

data class UIState(
  val loading: Boolean = false,
  val success: Boolean = false,
  val error: Boolean = false,
  val empty: Boolean = false
)
