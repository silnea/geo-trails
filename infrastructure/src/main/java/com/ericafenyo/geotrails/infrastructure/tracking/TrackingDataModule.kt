package com.ericafenyo.geotrails.infrastructure.tracking

import com.ericafenyo.geotrails.domain.repository.SensorRepository
import org.koin.dsl.module
import com.ericafenyo.geotrails.domain.repository.TripRepository

val trackingDataModule = module {
  single { LiveTrailLocalDataSource(get(), get(), get()) }
  single<TripRepository> { TripRepositoryImpl(get()) }
  // M-8: SensorRepository registered here — wraps AccelerometerReadingDao + SensorReadingDao
  single<SensorRepository> { SensorRepositoryImpl(get(), get()) }
}
