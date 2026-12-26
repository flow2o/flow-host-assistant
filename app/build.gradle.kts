plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.flowhost.assistant"
    signingConfigs {
        create("release") {
            val path = System.getenv("FLOW_HOST_KEYSTORE_PATH")
            if (path != null) {
                storeFile = file(path)
                storePassword = System.getenv("FLOW_HOST_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("FLOW_HOST_KEY_ALIAS")
                keyPassword = System.getenv("FLOW_HOST_KEY_PASSWORD")
            }
        }
    }
    compileSdk = 35
    defaultConfig {
        applicationId = "com.flowhost.assistant"
        minSdk = 29
        targetSdk = 35
        versionCode = 11
        versionName = "1.2.0"
    }
    buildTypes {
        getByName("release") {
            // Falls back to the debug key only until the keystore secrets are added (see README);
            // once they are, every release is signed the same way and updates install in place.
            signingConfig = if (System.getenv("FLOW_HOST_KEYSTORE_PATH") != null)
                signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.core:core-ktx:1.15.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
