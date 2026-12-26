plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "chat.client"
    compileSdk = 36
    defaultConfig {
        applicationId = "chat.client"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1"
    }
}

dependencies {
    implementation(project(":clientApp"))
    implementation(libs.androidx.activity.compose)
}
