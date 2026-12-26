plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    androidTarget()
    jvm("desktop")
    iosX64(); iosArm64(); iosSimulatorArm64()
    sourceSets {
        commonMain.dependencies {
            implementation(project(":shared"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
        }
        androidMain.dependencies { implementation(libs.androidx.activity.compose) }
        desktopMain.dependencies { implementation(compose.desktop.currentOs) }
    }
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

compose.desktop {
    application {
        mainClass = "chat.client.MainKt"
        nativeDistributions { packageName = "mqtt-chat-client"; packageVersion = "0.1.0" }
    }
}
