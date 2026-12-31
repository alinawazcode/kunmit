plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val githubClientId = providers.gradleProperty("kunmitGithubClientId")
    .orElse(providers.environmentVariable("KUNMIT_GITHUB_CLIENT_ID")).orElse("").get()
val githubAppSlug = providers.gradleProperty("kunmitGithubAppSlug")
    .orElse(providers.environmentVariable("KUNMIT_GITHUB_APP_SLUG")).orElse("").get()
require(githubClientId.matches(Regex("[A-Za-z0-9]*"))) { "Invalid GitHub client ID" }
require(githubAppSlug.matches(Regex("[A-Za-z0-9-]*"))) { "Invalid GitHub App slug" }

android {
    namespace = "com.alinawazcode.kunmit"
    compileSdk {
        version = release(37) {
            minorApiLevel = 0
        }
    }

    defaultConfig {
        applicationId = "com.alinawazcode.kunmit"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "0.2.0-preview"
        buildConfigField("String", "GITHUB_CLIENT_ID", "\"$githubClientId\"")
        buildConfigField("String", "GITHUB_APP_SLUG", "\"$githubAppSlug\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.core)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.coroutines.android)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.datastore.preferences)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.junit)
}
