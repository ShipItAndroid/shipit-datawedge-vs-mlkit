plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "dev.shipit.demo"
    compileSdk = 37

    defaultConfig {
        applicationId = "dev.shipit.datawedgevsmlkit"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    flavorDimensions += "state"
    productFlavors {
        create("broken") {
            dimension = "state"
            applicationIdSuffix = ".broken"
            resValue("string", "app_name", "Scan Bench (broken)")
        }
        create("fixed") {
            dimension = "state"
            applicationIdSuffix = ".fixed"
            resValue("string", "app_name", "Scan Bench (fixed)")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }
}

dependencies {
    val cameraxVersion = "1.7.0"

    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.13.0")

    implementation("com.google.mlkit:barcode-scanning:17.3.0")
    implementation("com.google.zxing:core:3.5.3")

    implementation("androidx.camera:camera-camera2:$cameraxVersion")
    implementation("androidx.camera:camera-lifecycle:$cameraxVersion")
    implementation("androidx.camera:camera-view:$cameraxVersion")
    implementation("androidx.camera:camera-mlkit-vision:$cameraxVersion")
}
