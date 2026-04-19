package com.ericafenyo.geotrails.ui

import kotlinx.coroutines.flow.StateFlow

interface Store<STATE, ACTION> {
  val state: StateFlow<STATE>
  fun dispatch(action: ACTION)
}
