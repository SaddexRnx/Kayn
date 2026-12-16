plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
}

val uploadKey = providers.environmentVariable("KEYSTORE_PATH").orNull

android {
  namespace = "io.github.saddexrnx.radardz"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "io.github.saddexrnx.kayen"
    minSdk = 24
    targetSdk = 36
    versionCode = 5
    versionName = "3.0"
    buildConfigField("String", "SERVER", "\"https://radar-dz.saddexbinz.workers.dev\"")
    ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
  }

  signingConfigs {
    // The same test key on every computer, so a new test build installs over the last one. Never used for the store.
    getByName("debug") { storeFile = rootProject.file("debug.keystore") }
    if (uploadKey != null) {
      create("release") {
        storeFile = file(uploadKey)
        storePassword = System.getenv("STORE_PASSWORD")
        keyAlias = System.getenv("KEY_ALIAS") ?: "upload"
        keyPassword = System.getenv("KEY_PASSWORD")
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
      signingConfig = signingConfigs.findByName("release")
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
