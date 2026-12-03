plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.itsjaymez.scoreit"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.itsjaymez.scoreit"
        minSdk = 26
        targetSdk = 35
        // CI sets VERSION_CODE from the build number so every APK installs over the last one.
        versionCode = (System.getenv("VERSION_CODE") ?: "1").toInt()
        versionName = "0.1." + (System.getenv("VERSION_CODE") ?: "0")
    }

    signingConfigs {
        // A shared key for sideloaded test builds, so each new APK updates the old one.
        // Not for the Play Store: make a private upload key for that (see README).
        create("sideload") {
            storeFile = rootProject.file("keystore/sideload.jks")
            storePassword = "scoreit-sideload"
            keyAlias = "sideload"
            keyPassword = "scoreit-sideload"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("sideload")
        }
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("sideload")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-ktx:1.10.1")
    implementation("androidx.webkit:webkit:1.12.1")
}
