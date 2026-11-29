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
    implementation(project(":legacy:feature:home"))
    implementation(project(":legacy:feature:calendar"))
    implementation(project(":legacy:feature:settings"))
    implementation(project(":legacy:feature:mood"))
    implementation(project(":legacy:feature:memo"))
    implementation(project(":legacy:feature:photo"))
    implementation(project(":legacy:core:designsystem"))
    implementation(project(":legacy:notifications"))
    implementation(project(":legacy:core:domain"))
    implementation(project(":legacy:core:data"))
    implementation(project(":legacy:auth"))
    implementation(project(":legacy:sync"))

    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
}
