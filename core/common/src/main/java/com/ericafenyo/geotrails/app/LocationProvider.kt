package com.ericafenyo.geotrails.app

import android.location.Location

interface LocationProvider {
  suspend fun getCurrentLocation(): Location
}
