import com.android.build.api.dsl.LibraryExtension

plugins {
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.android.library)
}

extensions.configure<LibraryExtension> {
  namespace = "com.ericafenyo.geotrails.feature.profile"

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
      "kotlinx.coroutines.ExperimentalCoroutinesApi",
    )
  }
}

dependencies {
  implementation(projects.domain)
  implementation(projects.core.model)
  implementation(projects.core.common)
  implementation(projects.core.ui)
  implementation(projects.data.settings)
  implementation(projects.data.user)
  implementation(projects.feature.auth)
  implementation(projects.database)

  implementation(libs.kotlin.stdlib)
  implementation(libs.kotlinx.coroutines.core)

  implementation(libs.androidx.compose.runtime)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.constraintlayout.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)

  implementation(platform(libs.koin.bom))
  implementation(libs.koin.android)
  implementation(libs.koin.compose)
  implementation(libs.koin.compose.viewmodel)

  implementation(libs.timber)
}
