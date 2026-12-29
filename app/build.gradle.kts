import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// The CI gives the number of its run as the version, and the release key by the environment.
// A local build has version 1 and is signed with the debug key.
val versionFromCi = System.getenv("VERSION_CODE")?.toInt() ?: 1
val keystore = System.getenv("KEYSTORE_FILE")

android {
    namespace = "io.github.joalien.tom"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.joalien.tom"
        minSdk = 31
        targetSdk = 36
        versionCode = versionFromCi
        versionName = "1.$versionFromCi"
    }

    signingConfigs {
        create("release") {
            if (keystore != null) {
                storeFile = file(keystore)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = "tom"
                keyPassword = System.getenv("KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName(if (keystore != null) "release" else "debug")
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.work:work-runtime-ktx:2.10.3")
}
