package com.ericafenyo.geotrails.infrastructure.user

import org.koin.dsl.module
import com.ericafenyo.geotrails.domain.repository.UserRepository

val userDataModule = module {
  single<UserRepository> { UserRepositoryImpl(get()) }
}
