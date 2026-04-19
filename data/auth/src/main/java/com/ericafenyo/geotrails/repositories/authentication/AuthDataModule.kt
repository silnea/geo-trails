package com.ericafenyo.geotrails.repositories.authentication

import com.ericafenyo.geotrails.repositories.account.AccountRepository
import com.ericafenyo.geotrails.repositories.account.accountRepository
import org.koin.dsl.module

val authDataModule = module {
  single<AccountRepository> { accountRepository(get()) }
}
