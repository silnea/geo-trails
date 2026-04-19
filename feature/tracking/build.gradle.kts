import com.android.build.api.dsl.LibraryExtension

plugins {
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.android.library)
  alias(libs.plugins.kotlin.serialization)
}

extensions.configure<LibraryExtension> {
  namespace = "com.ericafenyo.tracker"

  compileSdk = libs.versions.compileSdk.get().toInt()

  defaultConfig {
    minSdk = libs.versions.minSdk.get().toInt()
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  buildFeatures {
    compose = true
    buildConfig = false
  }
}

kotlin {
  compilerOptions {
    optIn.addAll(
      "androidx.compose.material3.ExperimentalMaterial3Api",
      "androidx.compose.foundation.ExperimentalFoundationApi",
    )
  }
}

dependencies {
  implementation(projects.database)
  implementation(projects.network)
  implementation(projects.domain)
  implementation(projects.feature.photo)
  implementation(projects.data.tracking)
  implementation(projects.core.logger)
  implementation(projects.core.model)
  implementation(projects.core.common)
  implementation(projects.core.ui)
  implementation(projects.core.datastore)
  implementation(projects.core.serialization)

  implementation(libs.androidx.datastore)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.startup)
  implementation(libs.androidx.work.runtime)

  implementation(libs.compose.runtime)
  implementation(libs.compose.ui)
  implementation(libs.compose.material)
  implementation(libs.compose.tooling.preview)
  implementation(libs.compose.viewmodel)
  implementation(libs.androidx.lifecycle.service)
  implementation(libs.maplibre.android)
  implementation(libs.androidx.compose.navigation)

  implementation(platform(libs.koin.bom))
  implementation(libs.koin.android)
  implementation(libs.koin.compose)
  implementation(libs.koin.compose.viewmodel)

  implementation(libs.google.gms.location)

  implementation(libs.kotlin.serialization.json)
  implementation(libs.kotlin.stdlib)

  implementation(libs.timber)
}
