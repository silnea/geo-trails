package com.ericafenyo.geotrails.repositories.photo

import com.ericafenyo.geotrails.repositories.photo.internal.PhotoRepositoryImpl
import org.koin.dsl.module

val photoDataModule = module {
  single { PhotoLocalDataSource() }
  single<PhotoRepository> { PhotoRepositoryImpl(get()) }
}
