import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

// Secrets that must never be committed live in local.properties (git-ignored) or come from CI as -P properties.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val mapsApiKey: String =
    (localProperties.getProperty("GOOGLE_MAPS_API_KEY")
        ?: project.findProperty("GOOGLE_MAPS_API_KEY") as String? ?: "").trim()

// Developer options password for release builds: only its hash, hex SHA-256 of "theriders-devopts:<password>"
// (e.g. `printf 'theriders-devopts:%s' "$PW" | shasum -a 256`). Empty = developer options can't be unlocked.
val devOptionsPasswordSha256: String =
    (localProperties.getProperty("DEV_OPTIONS_PASSWORD_SHA256")
        ?: project.findProperty("DEV_OPTIONS_PASSWORD_SHA256") as String? ?: "").trim().lowercase()

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.theriders"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "in.theriders"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.0.0-Alpha"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Backend's Google *Web* client ID (must also be in the backend's THERIDERS_GOOGLE_CLIENT_IDS).
        buildConfigField(
            "String",
            "GOOGLE_WEB_CLIENT_ID",
            "\"${project.findProperty("googleWebClientId")}\""
        )

        // Google Maps SDK, Places (New) and Routes API. Set GOOGLE_MAPS_API_KEY in local.properties.
        buildConfigField("String", "GOOGLE_MAPS_API_KEY", "\"$mapsApiKey\"")
        manifestPlaceholders["mapsApiKey"] = mapsApiKey

        buildConfigField("String", "DEV_OPTIONS_PASSWORD_SHA256", "\"$devOptionsPasswordSha256\"")
    }

    buildTypes {
        debug {
            buildConfigField(
                "String",
                "API_BASE_URL",
                "\"${project.findProperty("debug.api.baseurl") ?: "http://192.168.1.5:8081"}\""
            )
            manifestPlaceholders["usesCleartextTraffic"] = true
        }
        release {
            buildConfigField(
                "String",
                "API_BASE_URL",
                "\"${project.findProperty("theriders.releaseBaseUrl") ?: "https://api.theriders.in/"}\""
            )
            manifestPlaceholders["usesCleartextTraffic"] = false
            isMinifyEnabled = false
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
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    implementation(project(":domain"))
    implementation(project(":data"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.kotlinx.serialization.json)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.splashscreen)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.text.google.fonts)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.navigation.compose)

    // Hilt
    implementation(libs.hilt.android)
    implementation(libs.hilt.viewmodel.compose)
    ksp(libs.hilt.android.compiler)

    // Google Maps (Compose)
    implementation(libs.play.services.maps)
    implementation(libs.maps.compose)

    // Coil
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    // Google Services / Firebase (chat push)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)

    // Chat: Hilt-injected WorkManager workers (the factory is set up in TheRidersApplication)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    // Credential Manager support
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)

    // Google Identity library for Sign-In options
    implementation(libs.googleid)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}