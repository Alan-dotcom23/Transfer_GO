import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("org.jetbrains.kotlin.android")
    alias(libs.plugins.ksp)
}

// Cargar variables desde local.properties
val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}

val openWeatherApiKey = localProperties.getProperty("OPENWEATHER_API_KEY") ?: ""
val linceApiUrl = localProperties.getProperty("LINCE_API_URL")
    ?: "https://api-academica-lince.example.com/"

android {
    namespace = "com.proyecto.tgo"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.proyecto.tgo"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            buildConfigField("String", "OPENWEATHER_API_KEY", "\"$openWeatherApiKey\"")
            buildConfigField("String", "LINCE_API_URL", "\"$linceApiUrl\"")
        }
        release {
            buildConfigField("String", "OPENWEATHER_API_KEY", "\"$openWeatherApiKey\"")
            buildConfigField("String", "LINCE_API_URL", "\"$linceApiUrl\"")
            optimization {
                enable = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        compose = true
        buildConfig = true // Activa BuildConfig para generar la clase BuildConfig.kt
    }
}

dependencies {
    val room_version = "2.7.0"
    implementation("androidx.room:room-runtime:$room_version")
    implementation("androidx.room:room-ktx:$room_version")
    ksp("androidx.room:room-compiler:$room_version")

    // Retrofit para consumir la API del clima y académica
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")

    // Coil para cargar imágenes desde internet
    implementation("io.coil-kt:coil-compose:2.6.0")

    // OpenStreetMap para Android
    implementation("org.osmdroid:osmdroid-android:6.1.18")

    // Servicios de ubicación
    implementation("com.google.android.gms:play-services-location:21.1.0")

    // Lifecycle y Compose ViewModel
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.compose.material:material-icons-extended")

    // DataStore Preferences
    implementation("androidx.datastore:datastore-preferences:1.0.0")

    // Componentes Compose (BOM)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)

    // AndroidX Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // Tests
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}