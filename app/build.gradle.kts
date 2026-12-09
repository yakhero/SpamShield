plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "pk.sami.spamshield"
    compileSdk = 35

    defaultConfig {
        applicationId = "pk.sami.spamshield"
        minSdk = 29          // Android 10+ (Redmi 15C ships with Android 15)
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    // Fixed key committed to the repo so every CI build can update the
    // previous install instead of failing with "signature mismatch".
    // This is the standard public Android debug key format, not a secret.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
