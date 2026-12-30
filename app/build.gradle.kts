plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "drained.sleeptimer"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "drained.sleeptimer"
        minSdk = 26
        targetSdk = 37
        versionCode = 3
        versionName = "1.0"
    }

    // Optional permanent key from CI secrets; otherwise the debug key, so the APK is installable.
    val keystore = System.getenv("KEYSTORE_FILE")?.takeIf { it.isNotBlank() }
    // One fixed key for every build, so a new APK installs over the old one.
    // The debug key is not secret; a personal key can replace it through KEYSTORE_BASE64.
    signingConfigs {
        create("shared") {
            storeFile = file("../keystore/dtimer-debug.jks")
            storePassword = "android"
            keyAlias = "dtimer"
            keyPassword = "android"
        }
        if (keystore != null) create("release") {
            storeFile = file(keystore)
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName(if (keystore != null) "release" else "shared")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName(if (keystore != null) "release" else "shared")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.compose.animation:animation")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
}
