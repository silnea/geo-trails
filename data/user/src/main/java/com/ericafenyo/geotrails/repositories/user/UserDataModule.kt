package com.ericafenyo.geotrails.repositories.user

import org.koin.dsl.module

val userDataModule = module {
  single<UserRepository> { UserRepositoryImpl(get()) }
}
