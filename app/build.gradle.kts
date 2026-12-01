import java.util.Properties

plugins {
    alias(libs.plugins.convention.android.application.compose)
    alias(libs.plugins.convention.hilt)
    alias(libs.plugins.google.services)
}

// Machine-specific values that are not committed; see local.properties.example.
val localProperties =
    Properties().apply {
        rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
    }

android {
    defaultConfig {
        // The OAuth web client id Google sign-in issues ID tokens for. Without it the app still
        // builds and runs; only signing in reports a failure.
        buildConfigField("String", "WEB_CLIENT_ID", "\"${localProperties.getProperty("WEB_CLIENT_ID", "")}\"")
    }

    androidResources {
        generateLocaleConfig = true
        localeFilters += listOf("en", "ko")
    }
}

dependencies {
    implementation(project(":core:camera"))
    implementation(project(":core:domain"))
    implementation(project(":core:presentation"))
    implementation(project(":core:designsystem"))
    implementation(project(":feature:auth:api"))
    implementation(project(":feature:auth:impl:data"))
    implementation(project(":feature:journal:api"))
    implementation(project(":feature:journal:impl:data"))
    implementation(project(":feature:journal:impl:presentation"))
    implementation(project(":feature:reminder:api"))
    implementation(project(":feature:reminder:impl:data"))
    implementation(project(":feature:settings:api"))
    implementation(project(":feature:settings:impl:data"))
    implementation(project(":feature:settings:impl:presentation"))

    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.timber)
}
