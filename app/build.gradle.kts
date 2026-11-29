import java.util.Properties

plugins {
    alias(libs.plugins.convention.android.application.compose)
    alias(libs.plugins.convention.hilt)
    alias(libs.plugins.google.services)
}

android {
    defaultConfig {
        val props = Properties()
        rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(props::load)
        buildConfigField("String", "WEB_CLIENT_ID", "\"${props["WEB_CLIENT_ID"] ?: ""}\"")
    }

    androidResources {
        generateLocaleConfig = true
        localeFilters += listOf("en", "ko")
    }

    buildTypes {
        release {
            // The legacy sync code maps Firestore documents reflectively, which R8 would break.
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }
}

dependencies {
    implementation(project(":feature:home"))
    implementation(project(":feature:calendar"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:mood"))
    implementation(project(":feature:memo"))
    implementation(project(":feature:photo"))
    implementation(project(":core:designsystem"))
    implementation(project(":notifications"))
    implementation(project(":core:domain"))
    implementation(project(":core:data"))
    implementation(project(":auth"))
    implementation(project(":sync"))

    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
}
