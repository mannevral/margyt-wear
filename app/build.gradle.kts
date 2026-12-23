plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "dev.mannevral.margytwear"
    compileSdk = 35
    defaultConfig {
        applicationId = "dev.mannevral.margytwear.dexpayload"
        minSdk = 30
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0-dex-payload"
    }
    buildTypes {
        debug { isMinifyEnabled = false }
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.02.00"))
    compileOnly(project(":margyt-stubs"))
    compileOnly("org.jetbrains.kotlin:kotlin-stdlib:2.1.21")
    compileOnly("androidx.activity:activity-compose:1.10.0")
    compileOnly("androidx.compose.ui:ui")
    compileOnly("androidx.compose.ui:ui-tooling-preview")
    compileOnly("androidx.compose.foundation:foundation")
    compileOnly("androidx.compose.material3:material3")
    compileOnly("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    compileOnly("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
    compileOnly("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    compileOnly("androidx.media3:media3-exoplayer:1.5.1")
    compileOnly("androidx.media3:media3-ui:1.5.1")
}
