package com.ericafenyo.geotrails.model

data class UIState(
  val loading: Boolean = false,
  val success: Boolean = false,
  val error: Boolean = false,
  val empty: Boolean = false
)
