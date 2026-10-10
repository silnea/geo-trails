package com.ericafenyo.geotrails.repositories.photo

import com.ericafenyo.geotrails.repositories.photo.internal.PhotoRepositoryImpl
import org.koin.dsl.module
import com.ericafenyo.geotrails.domain.repository.PhotoRepository

val photoDataModule = module {
  single { PhotoLocalDataSource() }
  single<PhotoRepository> { PhotoRepositoryImpl(get()) }
}
