package com.ericafenyo.geotrails.infrastructure.trail

import org.koin.dsl.module
import com.ericafenyo.geotrails.domain.repository.TrailRepository

val trailDataModule = module {
  single { TrailLocalDataSource(get()) }
  single<TrailRepository> { trailRepository(get(), get()) }
}
