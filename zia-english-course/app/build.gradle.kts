plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.ferry.zia"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.ferry.zia"
        minSdk = 24
        targetSdk = 34
        // CI mengisi versionCode/versionName (naik tiap build) agar fitur update bisa membandingkan versi.
        versionCode = (project.findProperty("versionCode") as String?)?.toInt() ?: 1
        versionName = (project.findProperty("versionName") as String?) ?: "1.0.0"
    }

    // Kunci penandatangan tetap (dari CI via GitHub Secrets) supaya APK baru bisa menimpa APK lama.
    // Tanpa env ini (build lokal), Gradle memakai debug key bawaan.
    val ksFile = System.getenv("ZIA_KEYSTORE_FILE")
    if (!ksFile.isNullOrBlank()) {
        signingConfigs {
            create("zia") {
                storeFile = file(ksFile)
                storePassword = System.getenv("ZIA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ZIA_KEY_ALIAS") ?: "zia"
                keyPassword = System.getenv("ZIA_KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release { isMinifyEnabled = false }
        val z = signingConfigs.findByName("zia")
        if (z != null) {
            getByName("debug").signingConfig = z
            getByName("release").signingConfig = z
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    testOptions { unitTests { isIncludeAndroidResources = true } }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Tangkapan layar nyata di JVM (tanpa emulator): hanya untuk pengujian/pratinjau.
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
