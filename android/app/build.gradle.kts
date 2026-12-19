plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "app.deardecember"
    compileSdk = 36
    defaultConfig {
        applicationId = "app.deardecember"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }
    // Leave local release builds unsigned unless a complete upload key is supplied.
    val upload = listOf("STORE_FILE", "STORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD")
        .associateWith { providers.environmentVariable("DD_" + it).orNull }
    if (upload.values.any { it != null }) {
        require(upload.values.all { !it.isNullOrBlank() }) {
            "Provide all four DD_ signing variables or unset them for an unsigned build"
        }
        val playUpload = signingConfigs.create("playUpload") {
            storeFile = file(upload.getValue("STORE_FILE")!!)
            storePassword = upload.getValue("STORE_PASSWORD")
            keyAlias = upload.getValue("KEY_ALIAS")
            keyPassword = upload.getValue("KEY_PASSWORD")
        }
        buildTypes.getByName("release") { signingConfig = playUpload }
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
dependencies {
    implementation(project(":core"))
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.3")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
