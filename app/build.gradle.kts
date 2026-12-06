/* app/build.gradle.kts */

plugins {
    id("com.android.application")
    // Apply Kotlin Android plugin with an explicit version
    kotlin("android") version "1.9.0"
}

android {
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.myapp"
        minSdk = 21
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        // Debug signing config (generated automatically)
        getByName("debug") {
            // No changes needed for debug builds
        }
        // Define a proper release signing config if you have a keystore
        create("releaseConfig") {
            storeFile = file("keystore/release.keystore")
            storePassword = "YOUR_STORE_PASSWORD"
            keyAlias = "YOUR_KEY_ALIAS"
            keyPassword = "YOUR_KEY_PASSWORD"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            // Use the proper release signing config (or omit for unsigned builds)
            signingConfig = signingConfigs.getByName("releaseConfig")
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}

dependencies {
    // Kotlin stdlib version is supplied by the Kotlin plugin, no need to specify it here
    implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk8")
    // other dependencies …
}
