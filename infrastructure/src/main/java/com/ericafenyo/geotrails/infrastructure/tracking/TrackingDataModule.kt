package com.ericafenyo.geotrails.infrastructure.tracking

import com.ericafenyo.geotrails.domain.repository.LocationRecorder
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import com.ericafenyo.geotrails.domain.repository.TripRepository

val trackingDataModule = module {
  single { LiveTrailLocalDataSource(get(), get(), get()) }
  single<TripRepository> { TripRepositoryImpl(get()) }
  single<LocationRecorder> { GeoSenseLocationRecorder(androidContext(), get()) }
}
