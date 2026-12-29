plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.google.devtools.ksp)
}

android {
  namespace = "com.stardust.mixtracker"
  compileSdk { version = release(37) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.stardust.mixtracker"
    minSdk = 26
    targetSdk = 36
    versionCode = 13
    versionName = "2.2.3"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    vectorDrawables { useSupportLibrary = true }
  }

  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = System.getenv("KEY_ALIAS") ?: "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      isCrunchPngs = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
    debug { signingConfig = signingConfigs.getByName("debugConfig") }
  }

  packaging {
    resources {
      excludes += setOf(
        "META-INF/LICENSE*",
        "META-INF/NOTICE*",
        "META-INF/DEPENDENCIES",
        "META-INF/*.version"
      )
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
  }

  buildFeatures {
    viewBinding = true
    buildConfig = true
  }
}

kotlin {
  compilerOptions {
    jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
  }
}

configurations.implementation {
  exclude(group = "androidx.core", module = "core")
  exclude(group = "androidx.core", module = "core-ktx")
  exclude(group = "androidx.customview", module = "customview")
  exclude(group = "androidx.coordinatorlayout", module = "coordinatorlayout")
  exclude(group = "androidx.drawerlayout", module = "drawerlayout")
  exclude(group = "androidx.viewpager2", module = "viewpager2")
  exclude(group = "androidx.viewpager", module = "viewpager")
  exclude(group = "androidx.appcompat", module = "appcompat")
  exclude(group = "androidx.fragment", module = "fragment")
  exclude(group = "androidx.fragment", module = "fragment-ktx")
  exclude(group = "androidx.preference", module = "preference")
  exclude(group = "androidx.recyclerview", module = "recyclerview")
  exclude(group = "androidx.slidingpanelayout", module = "slidingpanelayout")
  exclude(group = "androidx.swiperefreshlayout", module = "swiperefreshlayout")
  exclude(group = "com.google.android.material", module = "material")
}

dependencies {
  // Samsung OneUI 8 Design Library (exclude unused Camera/MLKit QR dependencies to shrink APK size)
  implementation(libs.oneui.design) {
    exclude(group = "com.google.mlkit")
    exclude(group = "com.google.android.gms", module = "play-services-mlkit-barcode-scanning")
    exclude(group = "androidx.camera")
  }

  // AndroidX Core Architecture
  implementation(libs.androidx.activity.ktx)
  implementation(libs.androidx.constraintlayout)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.ktx)

  // Local Database (Room)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.room.ktx)
  ksp(libs.androidx.room.compiler)

  // Background Notifications (WorkManager)
  implementation(libs.androidx.work.runtime.ktx)

  // Coroutines & Networking (GitHub Releases In-App Updater)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.okhttp)

  // Unit & Instrumentation Tests
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.espresso.core)
}
