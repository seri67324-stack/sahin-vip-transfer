plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.sahintaksi.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.sahintaksi.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 3
        versionName = "3.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    // Temel AndroidX ve Lifecycle kütüphaneleri (AIDE ve standart Gradle uyumlu açık koordinatlar)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    // Jetpack Compose Material 3
    implementation(platform("androidx.compose:compose-bom:2024.11.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // OpenStreetMap haritası (API anahtarı gerektirmez)
    implementation("org.osmdroid:osmdroid-android:6.1.20")

    // Google Play Services Konum (FusedLocationProviderClient - Yüksek Doğruluk GPS)
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // Kotlin Coroutines (Asenkron konum alma ve periyodik araç takibi için)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")

    // Opsiyonel Google Maps Compose entegrasyon noktası:
    // Google Maps API anahtarınız hazır olduğunda aşağıdaki iki satırı aktif edebilirsiniz:
    // implementation("com.google.android.gms:play-services-maps:19.0.0")
    // implementation("com.google.maps.android:maps-compose:6.2.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
