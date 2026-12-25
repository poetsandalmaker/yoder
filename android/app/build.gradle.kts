import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

/*
  Version identity. The label is the build's wall clock in Mountain Time; the code is
  minutes since 2026-01-01 in the same zone, because versionCode is a signed 32-bit int
  and a full timestamp is a hundred times that. Both come from the zone rather than from
  this machine's clock, which is UTC.
*/
val mountain: ZoneId = ZoneId.of("America/Denver")
val builtAt: ZonedDateTime = ZonedDateTime.now(mountain)
val versionCodeMinutes: Int =
    ChronoUnit.MINUTES.between(ZonedDateTime.of(2026, 1, 1, 0, 0, 0, 0, mountain), builtAt).toInt()
val versionLabel: String = "alpha-" + builtAt.format(DateTimeFormatter.ofPattern("yyyy.MM.dd.HHmm"))

val keyProps = Properties().apply {
    rootProject.file("keystore/keystore.properties").inputStream().use { load(it) }
}

android {
    namespace = "com.yoder"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.yoder"
        minSdk = 28
        targetSdk = 35
        versionCode = versionCodeMinutes
        versionName = versionLabel
        // The unit is 32-bit only; the phone is 64-bit. One APK carries both.
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    signingConfigs {
        create("yoder") {
            storeFile = rootProject.file("keystore/" + keyProps.getProperty("storeFile"))
            storeType = keyProps.getProperty("storeType")
            storePassword = keyProps.getProperty("storePassword")
            keyAlias = keyProps.getProperty("keyAlias")
            keyPassword = keyProps.getProperty("keyPassword")
        }
    }

    buildTypes {
        // Debug builds carry the release key too, so a test build can always update an
        // installed one. Losing that means uninstalling before every test install.
        getByName("debug") {
            signingConfig = signingConfigs.getByName("yoder")
        }
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("yoder")
        }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.13")
}
