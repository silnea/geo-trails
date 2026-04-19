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

package com.ericafenyo.geotrails

import android.app.Application
import org.maplibre.android.MapLibre
import com.ericafenyo.geotrails.database.databaseModule
import com.ericafenyo.geotrails.di.appModule
import com.ericafenyo.geotrails.di.coilModule
import com.ericafenyo.geotrails.di.coroutinesModule
import com.ericafenyo.geotrails.di.themeModule
import com.ericafenyo.geotrails.di.viewModelModule
import com.ericafenyo.geotrails.domain.domainModule
import com.ericafenyo.geotrails.network.networkModule
import com.ericafenyo.geotrails.repositories.trail.trailDataModule
import com.ericafenyo.geotrails.repositories.authentication.authDataModule
import com.ericafenyo.geotrails.repositories.settings.settingsDataModule
import com.ericafenyo.geotrails.repositories.user.userDataModule
import com.ericafenyo.geotrails.repositories.photo.photoDataModule
import com.ericafenyo.geotrails.repositories.trip.trackingDataModule
import com.ericafenyo.libs.storage.storageModule
import com.ericafenyo.tracker.trackerModule
import com.ericafenyo.geotrails.BuildConfig
import io.sentry.android.core.SentryAndroid
import io.sentry.android.timber.SentryTimberIntegration
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import timber.log.Timber

class App : Application() {

  override fun onCreate() {
    super.onCreate()

    startKoin {
      androidLogger()
      androidContext(this@App)
      modules(
        storageModule,
        databaseModule,
        networkModule,
        trailDataModule,
        authDataModule,
        settingsDataModule,
        userDataModule,
        photoDataModule,
        trackingDataModule,
        coroutinesModule,
        domainModule,
        trackerModule,
        appModule,
        coilModule,
        themeModule,
        viewModelModule,
      )
    }

    // Initialize sentry logger service
    SentryAndroid.init(this) { options ->
      // Send timber error logs
      options.environment = getString(R.string.sentry_environment)
      options.dsn = ""
      options.addIntegration(SentryTimberIntegration())
    }

    if (BuildConfig.DEBUG) {
      Timber.plant(Timber.DebugTree())
    }

    MapLibre.getInstance(this)
  }
}
