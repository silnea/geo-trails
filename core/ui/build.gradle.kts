import com.android.build.api.dsl.LibraryExtension

plugins {
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.android.library)
}

extensions.configure<LibraryExtension> {
  namespace = "com.ericafenyo.geotrails.core.ui"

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
  implementation(projects.core.model)

  implementation(libs.kotlin.stdlib)
  implementation(libs.androidx.core)
  implementation(libs.compose.runtime)
  implementation(libs.compose.ui)
  implementation(libs.compose.constraintlayout)
  implementation(libs.compose.material)
  implementation(libs.compose.tooling.preview)
  implementation(libs.compose.coil)
  implementation(libs.lottie)

  implementation(platform(libs.koin.bom))
  implementation(libs.koin.android)
}
