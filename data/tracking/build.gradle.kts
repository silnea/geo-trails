import com.android.build.api.dsl.LibraryExtension

plugins {
  alias(libs.plugins.android.library)
}

extensions.configure<LibraryExtension> {
  namespace = "com.ericafenyo.geotrails.data.tracking"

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
  implementation(projects.database)
  implementation(projects.domain)
  implementation(projects.core.common)
  implementation(projects.core.logger)
  implementation(projects.core.model)
  implementation(projects.network)
  implementation(projects.core.datastore)

  implementation(libs.androidx.core)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.work.runtime)
  implementation(libs.kotlin.stdlib)
  implementation(libs.kotlinx.coroutines.core)

  implementation(platform(libs.koin.bom))
  implementation(libs.koin.android)

  implementation(libs.timber)
}
