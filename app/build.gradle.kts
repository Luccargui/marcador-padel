plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "es.marcadorpadel"
    compileSdk = 35

    defaultConfig {
        applicationId = "es.marcadorpadel"
        minSdk = 30          // Wear OS 3 o superior (Galaxy Watch 4 en adelante)
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    // Firma fija para que cada versión nueva se instale encima de la anterior.
    // (Es una app personal; si algún día la publicas en Play Store, usa una clave privada.)
    signingConfigs {
        create("personal") {
            storeFile = rootProject.file("keystore/marcador.jks")
            storePassword = "marcador123"
            keyAlias = "marcador"
            keyPassword = "marcador123"
        }
    }

    buildTypes {
        release {
            // Reduce mucho el tamaño del APK (más rápido de pasar al reloj)
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("personal")
        }
        debug {
            signingConfig = signingConfigs.getByName("personal")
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
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.wear.compose:compose-material:1.4.0")
    implementation("androidx.wear.compose:compose-foundation:1.4.0")
}
