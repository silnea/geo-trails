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

// geo-sense is not published yet, so it is built from source alongside this project. Expects the
// geo-sense repository checked out next to this one. Once it is on a Maven repository, delete this
// block and the same dependency resolves from there unchanged.
includeBuild("../geo-sense") {
  dependencySubstitution {
    substitute(module("com.silnea.geosense:geosense-android")).using(project(":android"))
  }
}

rootProject.name = "geo-trails"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(":app")
include(":domain")
include(":infrastructure")
include(":presentation")

// feature/

// data/

// core/
include(":core:common")
include(":core:logger")
