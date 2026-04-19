pluginManagement {
  repositories {
    gradlePluginPortal()
    google()
    mavenCentral()
  }
}
plugins {
  id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
    maven { url = uri("https://jitpack.io") }
  }
}

rootProject.name = "geo-trails"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(":app")
include(":database")
include(":domain")
include(":network")

// feature/
include(":feature:tracking")
include(":feature:dashboard")
include(":feature:trails")
include(":feature:auth")
include(":feature:profile")
include(":feature:explore")
include(":feature:diary")
include(":feature:photo")

// data/
include(":data:trails")
include(":data:auth")
include(":data:settings")
include(":data:user")
include(":data:photo")
include(":data:tracking")

// core/
include(":core:common")
include(":core:model")
include(":core:logger")
include(":core:ui")
include(":core:serialization")
include(":core:datastore")
