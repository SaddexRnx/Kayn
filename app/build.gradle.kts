import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
}

// Keys are optional. They come from the environment or from local.properties, never from the code.
val local = Properties().apply {
  val file = rootProject.file("local.properties")
  if (file.exists()) file.inputStream().use { load(it) }
}
fun key(name: String): String =
  (providers.environmentVariable(name).orNull ?: local.getProperty(name) ?: "").trim()
val uploadKey = providers.environmentVariable("KEYSTORE_PATH").orNull

android {
  namespace = "io.github.saddexrnx.radardz"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "io.github.saddexrnx.radardz"
    minSdk = 24
    targetSdk = 36
    versionCode = 3
    versionName = "1.2"
    buildConfigField("String", "FIRMS_MAP_KEY", "\"${key("FIRMS_MAP_KEY")}\"")
    ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
  }

  signingConfigs {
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
  implementation(libs.androidx.compose.material.icons.core)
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
