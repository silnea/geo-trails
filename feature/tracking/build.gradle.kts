import com.android.build.api.dsl.LibraryExtension

plugins {
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.android.library)
  alias(libs.plugins.kotlin.serialization)
}

extensions.configure<LibraryExtension> {
  namespace = "com.ericafenyo.tracker"

  compileSdk = libs.versions.compile.sdk.get().toInt()

  defaultConfig {
    minSdk = libs.versions.min.sdk.get().toInt()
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

  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.startup.runtime)
  implementation(libs.androidx.work.runtime)

  implementation(libs.androidx.compose.runtime)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.lifecycle.service)
  implementation(libs.maplibre.android)
  implementation(libs.androidx.navigation.compose)

  implementation(platform(libs.koin.bom))
  implementation(libs.koin.android)
  implementation(libs.koin.compose)
  implementation(libs.koin.compose.viewmodel)

  implementation(libs.google.play.services.location)

  implementation(libs.kotlinx.serialization.json)
  implementation(libs.kotlin.stdlib)

  implementation(libs.timber)

  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
}
