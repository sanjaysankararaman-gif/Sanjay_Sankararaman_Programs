import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.ksp)
}

// Load secrets from local.properties (ignored by git)
val localProperties = Properties().apply {
  val localPropertiesFile = rootProject.file("local.properties")
  if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use(::load)
  }
}
val tomtomApiKey: String = localProperties.getProperty("TOMTOM_API_KEY", "").trim()
val mapboxAccessToken: String = localProperties.getProperty("MAPBOX_ACCESS_TOKEN", "").trim()
val uploadStoreFile = providers.environmentVariable("ALARM_UPLOAD_STORE_FILE").orNull
val uploadStorePassword = providers.environmentVariable("ALARM_UPLOAD_STORE_PASSWORD").orNull
val uploadKeyAlias = providers.environmentVariable("ALARM_UPLOAD_KEY_ALIAS").orNull
val uploadKeyPassword = providers.environmentVariable("ALARM_UPLOAD_KEY_PASSWORD").orNull
val hasUploadSigning = listOf(uploadStoreFile, uploadStorePassword, uploadKeyAlias, uploadKeyPassword).all { !it.isNullOrBlank() }

android {
  namespace = "com.example.etaalarm"
  compileSdk = 37
  defaultConfig {
    applicationId = "com.example.etaalarm"
    minSdk = 26
    targetSdk = 37
    versionCode = 1
    versionName = "1.0.0"

    // TomTom powers the map and routing; Mapbox is used for place search.
    buildConfigField("String", "TOMTOM_API_KEY", "\"$tomtomApiKey\"")
    buildConfigField("String", "MAPBOX_ACCESS_TOKEN", "\"$mapboxAccessToken\"")
  }

  buildTypes {
    release {
      isMinifyEnabled = false
      if (hasUploadSigning) {
        signingConfig = signingConfigs.create("playUpload").apply {
          storeFile = file(requireNotNull(uploadStoreFile))
          storePassword = requireNotNull(uploadStorePassword)
          keyAlias = requireNotNull(uploadKeyAlias)
          keyPassword = requireNotNull(uploadKeyPassword)
        }
      }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    aidl = false
    buildConfig = true
    shaders = false
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  // Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)
  // Instrumented tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Local tests: jUnit, coroutines, Android runner
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)

  // Instrumented tests: jUnit rules and runners
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)

  // Navigation
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)

  // Room local database
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.room.ktx)
  ksp(libs.androidx.room.compiler)

  // Material Icons (for clean alarm, map, delete, add icons)
  implementation(libs.androidx.compose.material.icons.extended)

  // Google Play Services Location (for Geofencing API & FusedLocationProvider)
  implementation(libs.play.services.location)

  // WorkManager (for battery-friendly periodic ETA checks)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.open.location.code)
}
