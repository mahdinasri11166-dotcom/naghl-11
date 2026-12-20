import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.offlineshare"
    compileSdk = 35

    defaultConfig {
        resourceConfigurations += listOf("fa", "en", "ar")
        applicationId = "com.offlineshare"
        minSdk = 26
        targetSdk = 35
        versionCode = 105
        versionName = "4.13.6"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    packaging {
        jniLibs { useLegacyPackaging = true }
        resources {
            excludes += setOf(
                "META-INF/LICENSE.txt",
                "META-INF/NOTICE.txt",
                "META-INF/DEPENDENCIES",
                "META-INF/INDEX.LIST",
                "META-INF/*.kotlin_module"
            )
        }
    }

    flavorDimensions += "edition"
    productFlavors {
        create("full") {
            dimension = "edition"
            buildConfigField("boolean", "LITE", "false")
        }
        create("lite") {
            dimension = "edition"
            applicationIdSuffix = ".lite"
            versionNameSuffix = "-lite"
            buildConfigField("boolean", "LITE", "true")
        }
    }


    // Release signing: signing.properties or env SIGNING_*
    val signingProps = Properties().apply {
        val f = rootProject.file("signing.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    val storeFilePath = (signingProps.getProperty("storeFile") ?: System.getenv("SIGNING_STORE_FILE")).orEmpty()
    val storePasswordVal = (signingProps.getProperty("storePassword") ?: System.getenv("SIGNING_STORE_PASSWORD")).orEmpty()
    val keyAliasVal = (signingProps.getProperty("keyAlias") ?: System.getenv("SIGNING_KEY_ALIAS")).orEmpty()
    val keyPasswordVal = (signingProps.getProperty("keyPassword") ?: System.getenv("SIGNING_KEY_PASSWORD")).orEmpty()
    val releaseStore = sequenceOf(
        rootProject.file(storeFilePath),
        file(storeFilePath),
        rootProject.file("app/keystore/naghl-release.jks")
    ).firstOrNull { storeFilePath.isNotBlank() && it.exists() }
        ?: rootProject.file("app/keystore/naghl-release.jks").takeIf { it.exists() }

    signingConfigs {
        create("release") {
            if (releaseStore != null && storePasswordVal.isNotBlank() && keyAliasVal.isNotBlank()) {
                storeFile = releaseStore
                storePassword = storePasswordVal
                keyAlias = keyAliasVal
                keyPassword = keyPasswordVal.ifBlank { storePasswordVal }
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (releaseStore != null && storePasswordVal.isNotBlank() && keyAliasVal.isNotBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            // default debug signing
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        viewBinding = true
        buildConfig = true
        compose = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    implementation("dev.ffmpegkit-maintained:ffmpeg-kit-min:6.0.3")
    // On-device OCR for PDF → editable Word
    implementation("com.google.mlkit:text-recognition:16.0.1")
    // Persian / Arabic OCR (Tesseract) — better than Latin-only ML Kit for RTL scripts
    implementation("cz.adaptech.tesseract4android:tesseract4android:4.8.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")

    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.foundation:foundation")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
