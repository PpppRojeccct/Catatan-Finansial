plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.catatanfinansial.app"

    compileSdk = 35

    defaultConfig {
        applicationId = "com.catatanfinansial.app"

        minSdk = 23
        targetSdk = 35

        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {

    // =================================
    // COMPOSE BOM
    // =================================

    implementation(
        platform("androidx.compose:compose-bom:2024.12.01")
    )

    // =================================
    // ANDROID ACTIVITY
    // =================================

    implementation(
        "androidx.activity:activity-compose:1.12.2"
    )

    // =================================
    // JETPACK COMPOSE
    // =================================

    implementation("androidx.compose.ui:ui")

    implementation("androidx.compose.ui:ui-graphics")

    implementation("androidx.compose.ui:ui-tooling-preview")

    implementation("androidx.compose.material3:material3")

    implementation(
        "androidx.compose.material:material-icons-extended"
    )

    // =================================
    // LIFECYCLE
    // =================================

    implementation(
        "androidx.lifecycle:lifecycle-runtime-compose:2.10.0"
    )

    implementation(
        "androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0"
    )

    // =================================
    // ROOM DATABASE
    // =================================

    implementation(
        "androidx.room:room-runtime:2.8.4"
    )

    implementation(
        "androidx.room:room-ktx:2.8.4"
    )

    ksp(
        "androidx.room:room-compiler:2.8.4"
    )

    // =================================
    // DATASTORE
    // =================================

    implementation(
        "androidx.datastore:datastore-preferences:1.1.1"
    )

    // =================================
    // BIOMETRIC
    // =================================

    implementation(
        "androidx.biometric:biometric:1.1.0"
    )

    implementation(
        "androidx.fragment:fragment-ktx:1.8.5"
    )

    // =================================
    // DEBUG
    // =================================

    debugImplementation(
        "androidx.compose.ui:ui-tooling"
    )

}
