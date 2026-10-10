package com.ericafenyo.geotrails.infrastructure.photo

import org.koin.dsl.module
import com.ericafenyo.geotrails.domain.repository.PhotoRepository

val photoDataModule = module {
  single { PhotoLocalDataSource() }
  single<PhotoRepository> { PhotoRepositoryImpl(get()) }
}
