plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.ownagebyte.bytewatch"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "io.github.ownagebyte.bytewatch"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // The release pipeline passes the signing key in through these variables. Without them,
    // as on F-Droid or a contributor's computer, the release build is simply left unsigned.
    val keystorePath = providers.environmentVariable("BYTEWATCH_KEYSTORE_FILE").orNull
    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = providers.environmentVariable("BYTEWATCH_KEYSTORE_PASSWORD").orNull
                keyAlias = providers.environmentVariable("BYTEWATCH_KEY_ALIAS").orNull
                keyPassword = providers.environmentVariable("BYTEWATCH_KEY_PASSWORD").orNull
            }
        }
    }

    buildTypes {
        // A separate app ID lets a debug build be installed next to the release build.
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            signingConfig = signingConfigs.findByName("release")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    // Don't embed the encrypted dependency list that only Google can read; F-Droid asks for
    // this, and the libraries are already listed openly in gradle/libs.versions.toml.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

// Names the APKs after the build and version, such as bytewatch_release_1.2.0.apk.
androidComponents {
    onVariants { variant ->
        val version = android.defaultConfig.versionName
        variant.outputs.forEach { it.outputFileName.set("bytewatch_${variant.name}_$version.apk") }
    }
}

dependencies {
    // One Compose version set for the app and its instrumented tests; the tests need it too,
    // or the Compose test libraries have no version.
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    testImplementation(libs.junit)
    androidTestImplementation(composeBom)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}