import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.cashcounter.ledger"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.cashcounter.ledger"
    minSdk = 24
    targetSdk = 36
    val rawVersionName = (System.getenv("APP_VERSION_NAME") ?: "3.0.0").trim().removePrefix("v").removePrefix("V")
    val semVerMatch = Regex("^(\\d+)\\.(\\d+)\\.(\\d+)$").matchEntire(rawVersionName)
    val resolvedVersionName = if (semVerMatch != null) rawVersionName else "3.0.0"
    val resolvedVersionCode = if (semVerMatch != null) {
      val (maj, min, pat) = semVerMatch.destructured
      (maj.toInt() * 10_000) + (min.toInt() * 100) + pat.toInt()
    } else {
      30_000
    }
    versionCode = resolvedVersionCode
    versionName = resolvedVersionName

    androidResources {
      localeFilters += listOf("en", "hi", "ml", "ta")
    }

    val rawGithubRepo = (System.getenv("GITHUB_REPO") ?: (project.findProperty("GITHUB_REPO") as? String) ?: "sir-siren/Cassie").trim()
    val safeGithubRepo = if (Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$").matches(rawGithubRepo)) rawGithubRepo else "sir-siren/Cassie"
    buildConfigField("String", "GITHUB_REPO", "\"$safeGithubRepo\"")

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      // CI creates this file at the repository root before running the debug build.
      storeFile = rootProject.file("debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      ndk {
        abiFilters += listOf("arm64-v8a", "armeabi-v7a")
      }
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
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

  packaging {
    jniLibs {
      useLegacyPackaging = false
    }
  }

  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      all { test ->
        test.maxHeapSize = "1536m"
        val localRoboDir = file(
          "/home/appuser/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7"
        )
        if (localRoboDir.exists()) {
          test.systemProperty("robolectric.offline", "true")
          test.systemProperty("robolectric.dependency.dir", localRoboDir.absolutePath)
        }
      }
    }
  }

  lint {
    // Dependency & AGP versions are intentionally pinned as a verified compatible group.
    // Release builds intentionally ship ARM ABIs (arm64-v8a, armeabi-v7a) to keep APK size minimal.
    disable += setOf(
      "AndroidGradlePluginVersion",
      "GradleDependency",
      "NewerVersionAvailable",
      "ChromeOsAbiSupport",
    )
  }

  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

composeCompiler {
  stabilityConfigurationFiles.add(layout.projectDirectory.file("compose_compiler_config.conf"))
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.biometric)
  implementation(libs.androidx.profileinstaller)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.sqlite.ktx)
  implementation(libs.sqlcipher.android)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
}
