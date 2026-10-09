import com.android.build.api.dsl.LibraryExtension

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
  alias(libs.plugins.android.library)
}

extensions.configure<LibraryExtension> {
  namespace = "com.ericafenyo.geotrails.domain"

  compileSdk = libs.versions.compile.sdk.get().toInt()

  defaultConfig {
    minSdk = libs.versions.min.sdk.get().toInt()
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
}

dependencies {
  implementation(projects.core.logger)
  implementation(projects.core.model)
  implementation(projects.data.trails)
  implementation(projects.data.auth)
  implementation(projects.data.settings)
  implementation(projects.data.user)
  implementation(projects.data.photo)
  // data.tracking removed — TripRepository interface moved to :domain (M-7)
  implementation(projects.core.common)

  implementation(platform(libs.koin.bom))
  implementation(libs.koin.android)

  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.kotlin.stdlib)

  implementation(libs.timber)
}
