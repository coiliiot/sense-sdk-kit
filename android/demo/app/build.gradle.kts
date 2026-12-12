plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.coiliiot.sensesdkdemo"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.coiliiot.sensesdkdemo"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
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

    buildFeatures {
        compose = true
    }
}

dependencies {
    // The SDK itself, as an OEM developer would actually get it — compiled
    // .aars, not a reference to its source project. A raw file()
    // dependency like this doesn't carry transitive dependency metadata
    // the way a real Maven artifact would, so everything below is
    // declared explicitly to give the .aars what they need at runtime.
    //
    // Bluetooth part: needs only kotlinx-coroutines-android.
    implementation(files("../../sdk-ble/coiliiot-sense-ble-0.2.0.aar"))
    // Cloud part: needs the Firebase and coroutines lines below. An app
    // whose gateways run custom firmware (talking to its own cloud) leaves
    // out this .aar and the Firebase lines.
    implementation(files("../../sdk-cloud/coiliiot-sense-cloud-0.2.0.aar"))

    implementation(platform("com.google.firebase:firebase-bom:34.19.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-database")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")

    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation(platform("androidx.compose:compose-bom:2026.05.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
