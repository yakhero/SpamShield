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
        versionCode = 3
        versionName = "1.2"
    }

    // CI writes app/signing.keystore from the SIGNING_KEYSTORE_B64 repo secret.
    // No key is ever committed. Without the secret, Gradle's default debug key is used.
    val ciKey = file("signing.keystore")
    if (ciKey.exists()) {
        signingConfigs {
            getByName("debug") {
                storeFile = ciKey
                storePassword = System.getenv("SIGNING_STORE_PASSWORD") ?: "android"
                keyAlias = System.getenv("SIGNING_KEY_ALIAS") ?: "androiddebugkey"
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD") ?: "android"
            }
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
