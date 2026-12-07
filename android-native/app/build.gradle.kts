import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

fun loadSecretConfig(): Map<String, String> {
    val result = mutableMapOf<String, String>()

    // 1. Check ../mobile-app/.env (existing project environment config, untracked)
    val envFile = rootProject.file("../mobile-app/.env")
    if (envFile.exists()) {
        envFile.readLines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isNotEmpty() && !trimmed.startsWith("#") && trimmed.contains("=")) {
                val idx = trimmed.indexOf('=')
                val k = trimmed.substring(0, idx).trim()
                val v = trimmed.substring(idx + 1).trim().removeSurrounding("\"")
                if (v.isNotEmpty()) result[k] = v
            }
        }
    }

    // 2. Override with android-native/local.properties if provided
    val localPropsFile = rootProject.file("local.properties")
    if (localPropsFile.exists()) {
        val props = Properties()
        localPropsFile.inputStream().use { props.load(it) }
        props.stringPropertyNames().forEach { key ->
            val value = props.getProperty(key)?.trim().orEmpty()
            if (value.isNotEmpty()) result[key] = value
        }
    }

    return result
}

val secrets = loadSecretConfig()
fun secretValue(localKey: String, envKey: String): String =
    (secrets[localKey] ?: secrets[envKey] ?: "").replace("\"", "\\\"")

android {
    namespace = "com.ecosnap.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ecosnap.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 2
        versionName = "2.0.0-native"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val mapsKey = secretValue("MAPS_API_KEY", "EXPO_PUBLIC_GOOGLE_MAPS_API_KEY")
        manifestPlaceholders["MAPS_API_KEY"] = mapsKey

        buildConfigField("String", "FIREBASE_API_KEY", "\"${secretValue("FIREBASE_API_KEY", "EXPO_PUBLIC_FIREBASE_API_KEY")}\"")
        buildConfigField("String", "FIREBASE_AUTH_DOMAIN", "\"${secretValue("FIREBASE_AUTH_DOMAIN", "EXPO_PUBLIC_FIREBASE_AUTH_DOMAIN")}\"")
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${secretValue("FIREBASE_PROJECT_ID", "EXPO_PUBLIC_FIREBASE_PROJECT_ID")}\"")
        buildConfigField("String", "FIREBASE_STORAGE_BUCKET", "\"${secretValue("FIREBASE_STORAGE_BUCKET", "EXPO_PUBLIC_FIREBASE_STORAGE_BUCKET")}\"")
        buildConfigField("String", "FIREBASE_MESSAGING_SENDER_ID", "\"${secretValue("FIREBASE_MESSAGING_SENDER_ID", "EXPO_PUBLIC_FIREBASE_MESSAGING_SENDER_ID")}\"")
        buildConfigField("String", "FIREBASE_APP_ID", "\"${secretValue("FIREBASE_APP_ID", "EXPO_PUBLIC_FIREBASE_APP_ID")}\"")
    }

    buildTypes {
        release {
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

    androidResources {
        noCompress += "tflite"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.all {
            it.jvmArgs("-Dnet.bytebuddy.experimental=true")
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.datastore.preferences)
    implementation(libs.work.runtime.ktx)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.storage)
    implementation(libs.kotlinx.coroutines.play.services)

    implementation(libs.play.services.maps)
    implementation(libs.play.services.location)
    implementation(libs.maps.compose)

    implementation(libs.camerax.core)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)

    implementation(libs.mlkit.barcode.scanning)
    implementation(libs.litert)
    implementation(libs.androidx.exifinterface)
    implementation(libs.coil.compose)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.room.testing)
    testImplementation("org.json:json:20240303")

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
