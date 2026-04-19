package com.ericafenyo.geotrails.flux

interface ActionDispatcher<T> {
  fun dispatch(action: T)
}
