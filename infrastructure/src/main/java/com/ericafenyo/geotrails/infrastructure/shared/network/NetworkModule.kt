/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2021 Eric Afenyo
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.ericafenyo.geotrails.infrastructure.shared.network

import com.ericafenyo.geotrails.infrastructure.BuildConfig
import com.ericafenyo.geotrails.infrastructure.auth.remote.AccountService
import com.ericafenyo.geotrails.infrastructure.auth.remote.AuthApi
import com.ericafenyo.geotrails.infrastructure.auth.remote.accountService
import com.ericafenyo.geotrails.infrastructure.adventure.remote.AdventureApi
import com.ericafenyo.geotrails.infrastructure.trail.remote.TrailService
import com.ericafenyo.geotrails.infrastructure.trail.remote.trailService
import com.ericafenyo.geotrails.infrastructure.sync.remote.AnalysisService
import com.ericafenyo.geotrails.infrastructure.sync.remote.analysisService
import com.ericafenyo.geotrails.infrastructure.settings.remote.SettingsService
import com.ericafenyo.geotrails.infrastructure.settings.remote.SettingsServiceImpl
import com.ericafenyo.geotrails.infrastructure.user.remote.UserService
import com.ericafenyo.geotrails.infrastructure.user.remote.UserServiceImpl
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

val networkModule = module {
  single<UserService> { UserServiceImpl() }
  single<SettingsService> { SettingsServiceImpl() }
  single { AccessTokenHttpInterceptor(get()) }
  single {
    OkHttpClient.Builder().apply {
      if (BuildConfig.DEBUG) {
        addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BODY))
      }
      addInterceptor(get<AccessTokenHttpInterceptor>())
    }.build()
  }
  single {
    val json = Json { ignoreUnknownKeys = true }
    Retrofit.Builder()
      .baseUrl(BuildConfig.API_SERVER_URL)
      .client(get<OkHttpClient>())
      .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
      .build()
  }
  single<AuthApi> { get<Retrofit>().create(AuthApi::class.java) }
  single<AdventureApi> { get<Retrofit>().create(AdventureApi::class.java) }
  single<AccountService> { accountService(get()) }
  single<AnalysisService> { analysisService() }
  single<TrailService> { trailService() }
}
