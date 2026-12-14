plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val licenseSecret: String = (project.findProperty("LICENSE_SECRET") as String?) ?: System.getenv("LICENSE_SECRET") ?: ""

android {
    namespace = "com.example.typewriter"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.typewriter"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "0.2"
        buildConfigField("String", "LICENSE_SECRET", "\"$licenseSecret\"")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
