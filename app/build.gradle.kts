import java.util.Properties

plugins {
    id("com.android.application")
}

val signingProps = Properties().apply {
    val propFile = rootProject.file("keystore/signing.properties")
    if (propFile.exists()) {
        propFile.inputStream().use { load(it) }
    }
}

val resolvedKeystorePath: String? =
    System.getenv("DAWNCHORUS_KEYSTORE_PATH") ?: signingProps.getProperty("storeFile")
val resolvedStorePassword: String? =
    System.getenv("DAWNCHORUS_KEYSTORE_PASSWORD") ?: signingProps.getProperty("storePassword")
val resolvedKeyAlias: String? =
    System.getenv("DAWNCHORUS_KEY_ALIAS") ?: signingProps.getProperty("keyAlias")
val resolvedKeyPassword: String? =
    System.getenv("DAWNCHORUS_KEY_PASSWORD") ?: signingProps.getProperty("keyPassword")

val hasReleaseSigning = !resolvedKeystorePath.isNullOrBlank() &&
    rootProject.file(resolvedKeystorePath).exists() &&
    !resolvedStorePassword.isNullOrBlank() &&
    !resolvedKeyAlias.isNullOrBlank() &&
    !resolvedKeyPassword.isNullOrBlank()

android {
    namespace = "com.dawnchorus"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.dawnchorus"
        minSdk = 24
        targetSdk = 35
        versionCode = 58
        versionName = "2.7.7"
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("github") {
            dimension = "distribution"
            applicationId = "com.dawnchorus"
            buildConfigField("boolean", "IS_PLAY_STORE", "false")
            buildConfigField("boolean", "ENABLE_SELF_UPDATE", "true")
        }
        create("play") {
            dimension = "distribution"
            applicationId = "io.github.wenlei.wentiniao"
            buildConfigField("boolean", "IS_PLAY_STORE", "true")
            buildConfigField("boolean", "ENABLE_SELF_UPDATE", "false")
        }
    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(resolvedKeystorePath!!)
                storePassword = resolvedStorePassword
                keyAlias = resolvedKeyAlias
                keyPassword = resolvedKeyPassword
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
                enableV4Signing = true
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = false
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.viewpager:viewpager:1.0.0")
    implementation("com.google.code.gson:gson:2.11.0")
}
