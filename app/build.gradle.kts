import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.sqldelight)
}

// Versi aplikasi dibaca dari version.properties (satu sumber untuk APK dan UI).
val versionFile = rootProject.file("version.properties")
require(versionFile.isFile) {
    "version.properties tidak ditemukan di ${versionFile.absolutePath}."
}

fun versionProp(name: String): String {
    val raw = Properties().apply {
        versionFile.inputStream().use { load(it) }
    }.getProperty(name)?.trim()
    require(!raw.isNullOrEmpty()) { "version.properties: '$name' kosong atau tidak ada." }
    return raw
}

val appVersionCode = versionProp("versionCode").toIntOrNull()
    ?: error("version.properties: versionCode harus berupa angka.")
val appVersionName = versionProp("versionName")

android {
    namespace = "com.presensiku.app"
    compileSdk = libs.versions.androidCompileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.presensiku.app"
        minSdk = libs.versions.androidMinSdk.get().toInt()
        targetSdk = libs.versions.androidTargetSdk.get().toInt()
        versionCode = appVersionCode
        versionName = appVersionName
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
}

sqldelight {
    databases {
        create("PresensiDb") {
            packageName.set("com.presensiku.app.db")
            dialect("app.cash.sqldelight:sqlite-3-25-dialect:2.4.1")
        }
    }
}

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.sqldelight.runtime)
    implementation(libs.sqldelight.androidDriver)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.sqldelight.sqliteDriver)
}
