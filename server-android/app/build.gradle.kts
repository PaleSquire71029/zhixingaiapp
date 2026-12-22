plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.chaquo.python")
}

android {
    namespace = "us.zhixing.ai.server"
    compileSdk = 35

    defaultConfig {
        applicationId = "us.zhixing.ai.server.next"
        minSdk = 26
        targetSdk = 35
        versionCode = 8
        versionName = "0.4.4"

        ndk {
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

chaquopy {
    defaultConfig {
        version = "3.13"
        pip {
            // Keep the embedded app aligned with the Termux server dependency contract.
            options("--only-binary=:all:", "--find-links=wheels")
            install("-r", "../../server/requirements.txt")
        }
    }
    sourceSets {
        getByName("main") {
            // Reuse the exact same FastAPI / SQLite implementation as Termux.
            srcDir("../../server")
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")

    // Pinned SearchMob v26.11.02 metasearch core (five public, no-key engines).
    implementation("com.squareup.okhttp3:okhttp:4.12.1")
    implementation("org.jsoup:jsoup:1.23.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    // SearchMob upstream targets Kotlin 2.2; the server app remains on Kotlin 2.0.21.
    // Pin compatible coroutine artifacts so Gradle does not pull Kotlin 2.2 metadata.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
