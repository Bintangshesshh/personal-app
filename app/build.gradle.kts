plugins {
    alias(libs.plugins.application)
    alias(libs.plugins.kotlin)
    alias(libs.plugins.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
    alias(libs.plugins.protobuf)
}

android {
    namespace = "com.personallife.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.personallife.app"
        resValue("string", "app_name", "Personal Life")
        minSdk = 28
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = providers.environmentVariable("APP_VERSION_CODE").orNull?.toInt() ?: 1
        versionName = providers.environmentVariable("APP_VERSION_NAME").orNull ?: "0.1.0"
    }

    signingConfigs {
        System.getenv("SIGNING_FILE")?.let { path ->
            create("release") {
                storeFile = file(path)
                storePassword = System.getenv("STORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = if (providers.gradleProperty("shots").isPresent) ".debug.shots" else ".debug"
            resValue("string", "app_name", "Personal Life (debug)")
        }
        release { signingConfig = signingConfigs.findByName("release") }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

tasks.configureEach {
    if (name in setOf("assembleRelease", "bundleRelease", "packageRelease")) {
        doFirst {
            val required = listOf("SIGNING_FILE", "STORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD", "APP_VERSION_CODE", "APP_VERSION_NAME")
            val missing = required.filter { System.getenv(it).isNullOrBlank() }
            check(missing.isEmpty()) { "Release build requires signing and version environment variables: ${missing.joinToString()}" }
            check(file(requireNotNull(System.getenv("SIGNING_FILE"))).isFile) { "Release keystore file is unavailable" }
        }
    }
}

kotlin { jvmToolchain(17) }
room { schemaDirectory("$projectDir/schemas") }
protobuf {
    protoc { artifact = "com.google.protobuf:protoc:4.28.3" }
    generateProtoTasks {
        all().forEach { task -> task.builtins { create("java") { option("lite") } } }
    }
}

dependencies {
    implementation(libs.activity.compose)
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.preview)
    debugImplementation(libs.compose.tooling)
    implementation(libs.health)
    implementation(libs.protobuf.javalite)
    implementation(libs.bcprov)
    debugImplementation(libs.location)
    implementation(libs.material3)
    implementation(libs.navigation)
    implementation(libs.lifecycle.runtime)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation)
    ksp(libs.hilt.compiler)
    implementation(libs.room.runtime)
    ksp(libs.room.compiler)
    implementation(libs.datastore)
    implementation(libs.coroutines.android)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    androidTestImplementation(libs.runner)
    androidTestImplementation(libs.room.testing)
}
