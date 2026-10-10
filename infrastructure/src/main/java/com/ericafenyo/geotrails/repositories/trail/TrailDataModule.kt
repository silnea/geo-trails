package com.ericafenyo.geotrails.repositories.trail

import com.ericafenyo.geotrails.repositories.trail.internal.trailRepository
import org.koin.dsl.module

val trailDataModule = module {
  single { TrailLocalDataSource(get()) }
  single<TrailRepository> { trailRepository(get(), get()) }
}
