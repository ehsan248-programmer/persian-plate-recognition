plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.golshan.plakyab"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.golshan.plakshenas"
        minSdk = 26
        targetSdk = 35
        versionCode = 109
        versionName = "5.59"
    }

    buildTypes {
        debug {
            // فقط ABI گوشی تست؛ کتابخانه‌ی ONNX برای هر ABI چند مگابایته و نصب رو کند می‌کنه
            val debugAbis = (project.findProperty("plakyab.debugAbis") as String? ?: "arm64-v8a")
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }
            ndk { abiFilters += debugAbis }
        }
        release {
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
            // کوچک‌کردن کد و منابع: نصب و شروع سریع‌تر (حتماً نسخه‌ی release رو روی گوشی تست کن)
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    // مدل‌های ONNX نباید فشرده بشن
    androidResources {
        noCompress += "onnx"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    // Compose
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")

    // CameraX
    implementation("androidx.camera:camera-core:1.4.1")
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")

    // موتور تشخیص همه‌ی پلاک‌ها (YOLO + CNN) روی ONNX Runtime
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.20.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
