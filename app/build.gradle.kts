plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "pk.sami.spamshield"
    compileSdk = 36

    defaultConfig {
        applicationId = "pk.sami.spamshield"
        minSdk = 29          // Android 10+
        targetSdk = 36       // Google Play requirement from 31 Aug 2026
        versionCode = 4
        versionName = "1.3"
    }

    // Signing for GitHub (sideload) builds only. This is NOT the Google Play upload key,
    // which must live in a separate secret when a Play release is set up.
    // CI writes app/signing.keystore from the SIGNING_KEYSTORE_B64 repo secret; no key is committed.
    // Without the secret, the release APK falls back to the throwaway debug key.
    val distKey = file("signing.keystore")
    signingConfigs {
        if (distKey.exists()) {
            create("dist") {
                storeFile = distKey
                storePassword = System.getenv("SIGNING_STORE_PASSWORD") ?: "android"
                keyAlias = System.getenv("SIGNING_KEY_ALIAS") ?: "androiddebugkey"
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD") ?: "android"
            }
        }
    }

    buildTypes {
        getByName("release") {
            isDebuggable = false
            isMinifyEnabled = false
            signingConfig = if (distKey.exists()) signingConfigs.getByName("dist") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { buildConfig = true }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
