import com.android.build.api.dsl.ApplicationExtension

/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2022 Eric Afenyo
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


plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.kotlin.serialization)
}

extensions.configure<ApplicationExtension> {
  namespace = "com.ericafenyo.geotrails"

  compileSdk = libs.versions.compile.sdk.get().toInt()

  defaultConfig {
    applicationId = "com.ericafenyo.geotrails"
    minSdk = libs.versions.min.sdk.get().toInt()
    targetSdk = 36
    versionName = findProperty("VERSION_NAME").toString()
    versionCode = 1

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    vectorDrawables.useSupportLibrary = true

    multiDexEnabled = true

    buildConfigField("String", "SENTRY_DSN", "\"${findProperty("SENTRY_DSN")}\"")
    buildConfigField("String", "MAPBOX_PUBLIC_TOKEN", "\"${findProperty("MAPBOX_PUBLIC_TOKEN")}\"")
  }

  buildTypes {
    release {
      isMinifyEnabled = false
      proguardFiles(
        getDefaultProguardFile("proguard-android-optimize.txt"),
        "proguard-rules.pro"
      )
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  buildFeatures {
    compose = true
    buildConfig = true
  }

}


kotlin {
  compilerOptions {
    optIn.addAll(
      "androidx.compose.material3.ExperimentalMaterial3Api",
      "androidx.compose.foundation.ExperimentalFoundationApi",
      "kotlinx.coroutines.ExperimentalCoroutinesApi",
      "-XXLanguage:+PropertyParamAnnotationDefaultTargetMode",
    )
  }
}

dependencies {
  implementation(projects.database)
  implementation(projects.domain)
  implementation(projects.core.logger)
  implementation(projects.core.model)
  implementation(projects.network)
  implementation(projects.data.trails)
  implementation(projects.data.auth)
  implementation(projects.data.settings)
  implementation(projects.data.user)
  implementation(projects.data.photo)
  implementation(projects.data.tracking)
  implementation(projects.core.common)
  implementation(projects.feature.tracking)
  implementation(projects.feature.dashboard)
  implementation(projects.feature.trails)
  implementation(projects.feature.auth)
  implementation(projects.feature.profile)
  implementation(projects.feature.explore)
  implementation(projects.feature.diary)
  implementation(projects.feature.photo)
  implementation(projects.core.datastore)
  implementation(projects.core.ui)

  testImplementation(libs.junit)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.espresso.core)

  implementation(libs.androidx.activity)
  implementation(libs.androidx.constraintlayout)
  implementation(libs.androidx.core)
  implementation(libs.androidx.lifecycle.livedata)
  implementation(libs.androidx.lifecycle.runtime)
  implementation(libs.material)
  implementation(libs.androidx.preference)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.security.crypto)
  implementation(libs.androidx.work.runtime)

  implementation(libs.androidx.activity.compose)
  implementation(libs.coil.compose)
  implementation(libs.androidx.constraintlayout.compose)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.compose.ui.tooling.preview)
  debugImplementation(libs.androidx.compose.ui.tooling)

  implementation(libs.databinding.ktx)

  implementation(libs.flexbox)

  implementation(libs.glide)

  implementation(libs.google.play.services.location)

  implementation(libs.kotlinx.serialization.json)
  implementation(libs.kotlin.stdlib)

  implementation(libs.lottie)

  implementation(libs.maplibre.android)


  implementation(libs.material.rating.bar)

  implementation(libs.sentry.android)

  implementation(libs.sentry.android.timber)

  implementation(libs.timber)

//   debugImplementation(libs.leakcanary.android)

  implementation(libs.androidx.lifecycle.viewmodel.compose)


  implementation(platform(libs.koin.bom))
  implementation(libs.koin.android)
  implementation(libs.koin.compose)
  implementation(libs.koin.compose.viewmodel)
}

