plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
}

val uploadKey = providers.environmentVariable("KEYSTORE_PATH").orNull

android {
  namespace = "io.github.saddexrnx.kayn"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "io.github.saddexrnx.kayn"
    minSdk = 24
    targetSdk = 36
    versionCode = 8
    versionName = "3.3"
    buildConfigField("String", "SERVER", "\"https://radar-dz.saddexbinz.workers.dev\"")
    // The copy people download is for phones only, which makes it much smaller. Test builds also run on a computer.
    ndk { abiFilters += if (providers.gradleProperty("phones").isPresent) listOf("arm64-v8a", "armeabi-v7a") else listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
  }

  signingConfigs {
    // The same test key on every computer, so a new test build installs over the last one. Never used for the store.
    getByName("debug") { storeFile = rootProject.file("debug.keystore") }
    if (uploadKey != null) {
      create("release") {
        storeFile = file(uploadKey)
        storePassword = System.getenv("STORE_PASSWORD")
        keyAlias = System.getenv("KEY_ALIAS") ?: "kayn"
        keyPassword = System.getenv("KEY_PASSWORD") ?: storePassword
      }
    }
  }

  buildTypes {
    release {
      // Not shrunk during the beta: the code that people run is exactly the code that was tested.
      isMinifyEnabled = false
      // Since 3.2 the published app has its own key, which is never in this repository.
      // Without it, a release you build yourself gets the test key, so it can't replace the published app.
      signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  lint { disable += "MissingTranslation" }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.androidx.work)
  implementation(libs.maplibre)
  implementation(libs.okhttp)
  testImplementation(libs.junit)
  testImplementation(libs.json)
}
