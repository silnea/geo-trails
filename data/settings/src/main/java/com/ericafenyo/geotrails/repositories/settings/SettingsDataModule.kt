package com.ericafenyo.geotrails.repositories.settings

import org.koin.dsl.module

val settingsDataModule = module {
  single { SettingsLocalDataSource() }
  single { SettingsRemoteDataSource(get()) }
  single<SettingsRepository> { SettingsRepositoryImpl(get(), get()) }
}
