plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose)
}

android {
    namespace = "com.hajjaj.capro"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.hajjaj.capro"
        // أندرويد 7 وطالع، حتى الأجهزة القديمة
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // ملفات قراءة النص ما تنضغط
    androidResources {
        noCompress += "traineddata"
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons)
    implementation(libs.activity.compose)
    implementation(libs.biometric)
    implementation(libs.doc.scanner)
    implementation(libs.tesseract)
    implementation(libs.exif)
}
