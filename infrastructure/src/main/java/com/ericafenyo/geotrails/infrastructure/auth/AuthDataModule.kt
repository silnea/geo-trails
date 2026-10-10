package com.ericafenyo.geotrails.infrastructure.auth

import com.ericafenyo.geotrails.domain.repository.AccountRepository
import org.koin.dsl.module

val authDataModule = module {
  single<AccountRepository> { accountRepository(get()) }
}
