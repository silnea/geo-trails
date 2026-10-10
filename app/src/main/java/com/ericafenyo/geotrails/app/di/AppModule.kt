/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2020 Eric Afenyo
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

package com.ericafenyo.geotrails.app.di

import android.content.ClipboardManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import com.ericafenyo.geotrails.app.LocationProvider
import com.ericafenyo.geotrails.app.internal.LocationProviderImpl
import com.ericafenyo.geotrails.infrastructure.settings.DataStorePreferenceStorageImpl
import com.ericafenyo.geotrails.domain.repository.PreferenceStorage
import com.ericafenyo.geotrails.domain.model.CredentialsManager
import com.ericafenyo.geotrails.app.util.credentials.EncryptedCredentialsManager
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val appModule = module {
  single<CredentialsManager> { EncryptedCredentialsManager(get()) }
  single<PreferenceStorage> { DataStorePreferenceStorageImpl(get()) }
  single<LocationProvider> { LocationProviderImpl(androidContext()) }
  single { androidContext().applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager }
  single { androidContext().applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager }
  single { androidContext().applicationContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }
}
