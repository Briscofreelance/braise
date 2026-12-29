import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "app.braise"
    compileSdk = 36
    defaultConfig {
        applicationId = "app.braise"
        minSdk = 31
        targetSdk = 36
        versionCode = 4
        versionName = "1.1"
    }
    // Clé de publication : seulement si signature.properties est à la racine (jamais versionné).
    // Sinon, clé de développement de ce PC (usage personnel).
    val signature = rootProject.file("signature.properties")
    if (signature.exists()) {
        val p = Properties().apply { signature.inputStream().use { load(it) } }
        signingConfigs.create("publication") {
            storeFile = file(p.getProperty("storeFile"))
            storePassword = p.getProperty("storePassword")
            keyAlias = p.getProperty("keyAlias")
            keyPassword = p.getProperty("keyPassword")
        }
    }
    buildTypes { release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("publication") ?: signingConfigs.getByName("debug")
        } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("androidx.health.connect:connect-client:1.1.0")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    testImplementation("junit:junit:4.13.2")
}
