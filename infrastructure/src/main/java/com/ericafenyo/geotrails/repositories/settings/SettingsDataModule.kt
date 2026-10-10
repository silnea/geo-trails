package com.ericafenyo.geotrails.repositories.settings

import org.koin.dsl.module
import com.ericafenyo.geotrails.domain.repository.SettingsRepository

val settingsDataModule = module {
  single { SettingsLocalDataSource() }
  single { SettingsRemoteDataSource(get()) }
  single<SettingsRepository> { SettingsRepositoryImpl(get(), get()) }
}
