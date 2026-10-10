package com.ericafenyo.geotrails.repositories.trip

import com.ericafenyo.geotrails.repositories.sensor.SensorRepository
import com.ericafenyo.geotrails.repositories.sensor.SensorRepositoryImpl
import org.koin.dsl.module

val trackingDataModule = module {
  single { LiveTrailLocalDataSource(get(), get(), get()) }
  single<TripRepository> { TripRepositoryImpl(get()) }
  // M-8: SensorRepository registered here — wraps AccelerometerReadingDao + SensorReadingDao
  single<SensorRepository> { SensorRepositoryImpl(get(), get()) }
}
