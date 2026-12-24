plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

/** Движок ИИ. Менять только вместе с файлом модели в ai/Integrity.kt и после «Проверка ИИ-модели» в Actions. */
val engine = "0.20.1"

android {
    namespace = "rs.dusa.srpski"
    compileSdk = 36

    defaultConfig {
        applicationId = "rs.dusa.srpski"
        minSdk = 31
        targetSdk = 36
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "0.1." + (System.getenv("GITHUB_RUN_NUMBER") ?: "0")
        buildConfigField("boolean", "TEST_ENTRY", "false")
        buildConfigField("String", "ENGINE", "\"$engine\"")
    }

    signingConfigs {
        // Один и тот же ключ для всех сборок: новую версию можно ставить поверх старой без потери прогресса.
        create("dusa") {
            storeFile = file("dusa.keystore")
            storePassword = "dusa-srpski"
            keyAlias = "dusa"
            keyPassword = "dusa-srpski"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("dusa")
        }
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("dusa")
        }
        // Только для скриншотов на эмуляторе: такая же сборка, но со служебным входом. Людям не выдаётся.
        create("shots") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
            applicationIdSuffix = ".shots"
            buildConfigField("boolean", "TEST_ENTRY", "true")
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
    packaging {
        jniLibs { useLegacyPackaging = true }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.06.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.navigation:navigation-compose:2.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("com.google.ai.edge.litertlm:litertlm-android:$engine")
    testImplementation("junit:junit:4.13.2")
}
