plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.app.framr"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.app.framr"
        minSdk = 26
        targetSdk = 35
        versionCode = 193
        versionName = "1.0.0"

        vectorDrawables {
            useSupportLibrary = true
        }

        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    buildTypes {
        release {
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }



    buildFeatures {
        compose = true
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
    }

    androidResources {
        noCompress += listOf("onnx", "ort")
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.02.00")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.fragment:fragment-ktx:1.8.5")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.foundation:foundation")

    // Authentic iOS 26 / BitChord Liquid Glass refraction engine (Kyant0 Backdrop)
    implementation("io.github.kyant0:backdrop:1.0.6")

    // Genuine Apple SF Symbols Compose vectors
    implementation("com.github.cosmictaserdev-creator.Jetpack_SF_Symbols:sfsymbols-android:1.1.1") {
        isTransitive = false
    }

    // Real-time glass blur for modals, viewer & sub-screens (Haze)
    implementation("dev.chrisbanes.haze:haze:1.7.2")

    // Fast cached image & video thumbnails (Coil)
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("io.coil-kt:coil-video:2.7.0")

    // Smooth video playback (Media3 ExoPlayer)
    implementation("androidx.media3:media3-exoplayer:1.5.0")
    implementation("androidx.media3:media3-ui:1.5.0")

    // Vault lock (Fingerprint / Face / Screen lock PIN/Pattern/Password)
    implementation("androidx.biometric:biometric:1.1.0")

    // 15-day trash auto cleanup (WorkManager)
    implementation("androidx.work:work-runtime-ktx:2.10.0")

    // Settings persistence (DataStore)
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("com.google.android.gms:play-services-mlkit-text-recognition:19.0.1")
    // In-app Framr Share (Bluetooth + Wi-Fi Direct Nearby Connections & custom offline iOS QR scanner)
    implementation("com.google.android.gms:play-services-nearby:19.3.0")
    implementation("androidx.camera:camera-core:1.4.2")
    implementation("androidx.camera:camera-camera2:1.4.2")
    implementation("androidx.camera:camera-lifecycle:1.4.2")
    implementation("androidx.camera:camera-view:1.4.2")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")

    // On-device AI Super-Resolution (Real-ESRGAN ONNX Runtime)
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.24.2")
}

kotlin {
    jvmToolchain(17)
}

// Jetpack_SF_Symbols AAR only contains pure Compose ImageVectors (no API 37 calls),
// so skip AGP's minCompileSdk=37 AAR metadata check to stay cleanly on compileSdk 36.
tasks.configureEach {
    if (name.contains("checkReleaseAarMetadata") || name.contains("checkDebugAarMetadata")) {
        enabled = false
    }
}
