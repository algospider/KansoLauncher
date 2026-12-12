plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.algospider.kansolauncher.core.designsystem"
    compileSdk = 36

    defaultConfig {
        minSdk = 29
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlin {
        jvmToolchain(21)
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    api(project(":core:domain"))
    implementation("androidx.core:core-ktx:1.17.0")

    val composeBom = platform("androidx.compose:compose-bom:2026.05.01")
    implementation(composeBom)
    api("androidx.compose.ui:ui")
    api("androidx.compose.ui:ui-graphics")
    api("androidx.compose.foundation:foundation")
    api("androidx.compose.material3:material3")
    api("androidx.compose.material:material-icons-extended:1.7.8")
    api("androidx.graphics:graphics-shapes:1.1.0")
    api("io.github.fletchmckee.liquid:liquid:1.1.1")
}
