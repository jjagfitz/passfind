plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "dev.omni.home"
    compileSdk = 34

    defaultConfig {
        applicationId = "dev.omni.home"
        minSdk = 25
        // Fire OS 7 is Android 9 (API 28); targeting it keeps behaviour identical to what the TV runs.
        targetSdk = 28
        versionCode = 1
        versionName = "1.0"
        ndk { abiFilters += "armeabi-v7a" }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Sideload-only app: sign with the local debug key.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    lint {
        // targetSdk 28 is intentional (matches Fire OS 7); not a Play Store app.
        disable += "ExpiredTargetSdkVersion"
    }
}
