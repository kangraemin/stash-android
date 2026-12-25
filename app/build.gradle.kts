plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("kotlin-parcelize")
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.android.junit5)
}

android {
    namespace = "com.kangraemin.stash"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.kangraemin.stash"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // 요약 서버 주소. 비워 두면 요약 기능이 꺼지고 아무것도 보내지 않는다. (-PSUMMARIZE_API_URL=... 또는 ~/.gradle/gradle.properties)
        buildConfigField("String", "SUMMARIZE_API_URL", "\"${findProperty("SUMMARIZE_API_URL") ?: ""}\"")
        buildConfigField("String", "REVENUECAT_API_KEY", "\"${findProperty("REVENUECAT_API_KEY") ?: "placeholder_key"}\"")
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
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

ksp {
    arg("circuit.codegen.mode", "hilt")
}

dependencies {
    // AndroidX
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)

    // Circuit (Slack)
    implementation(libs.circuit.foundation)
    implementation(libs.circuit.codegen.annotations)
    ksp(libs.circuit.codegen)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // WorkManager
    implementation(libs.workmanager.runtime)
    implementation(libs.hilt.work)
    ksp(libs.hilt.work.compiler)

    // Browser (Chrome Custom Tab)
    implementation(libs.androidx.browser)

    // DataStore
    implementation(libs.androidx.datastore.preferences)

    // OkHttp
    implementation(libs.okhttp)

    // RevenueCat
    implementation(libs.revenuecat.purchases)

    // Coil
    implementation(libs.coil.compose)

    // ONNX Runtime
    implementation(libs.onnxruntime.android)

    // Unit Testing
    testImplementation(libs.junit5.api)
    testRuntimeOnly(libs.junit5.engine)
    testImplementation(libs.junit5.params)
    testImplementation(libs.turbine)
    testImplementation(libs.molecule.runtime)
    testImplementation(libs.mockk)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.circuit.test)

    // Android Testing
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)

    // Debug
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
