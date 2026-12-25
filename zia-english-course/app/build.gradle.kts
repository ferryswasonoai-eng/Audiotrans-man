import java.net.URI
import java.security.MessageDigest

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
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") } // HP saja; memperkecil APK
    }
    packaging { jniLibs { useLegacyPackaging = true } } // pustaka native dikompresi di APK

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

// sherpa-onnx (mesin TTS Kokoro) hanya tersedia sebagai AAR di GitHub Releases: diunduh sekali, dicek SHA-256.
// Tetap di 1.x: seri 2.x tidak lagi menyertakan espeak-ng untuk membaca kata di luar kamus.
val sherpaVersion = "1.13.8"
val sherpaSha256 = "b22c3fc1b6a45666d28892bb2f7694beeb77a8362d7ebd77c1a5431ec9435471"
val sherpaAar = layout.projectDirectory.file("libs/sherpa-onnx-$sherpaVersion.aar").asFile
if (!sherpaAar.exists()) {
    val bytes = URI(
        "https://github.com/k2-fsa/sherpa-onnx/releases/download/v$sherpaVersion/" +
            "sherpa-onnx-static-link-onnxruntime-$sherpaVersion.aar",
    ).toURL().readBytes()
    val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    check(sha == sherpaSha256) { "SHA-256 sherpa-onnx tidak cocok: $sha" }
    sherpaAar.parentFile.mkdirs()
    sherpaAar.writeBytes(bytes)
}

dependencies {
    implementation(files(sherpaAar))
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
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
