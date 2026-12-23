plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "dev.mannevral.margytstubs"
    compileSdk = 35
    defaultConfig { minSdk = 30 }
}
kotlinOptions { jvmTarget = "17" }
dependencies {
    compileOnly("androidx.media3:media3-ui:1.5.1")
}
