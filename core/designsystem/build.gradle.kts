plugins {
    alias(libs.plugins.convention.android.library.compose)
}

android {
    namespace = "com.bossmg.android.designsystem"
}

dependencies {
    implementation(project(":core:domain"))

    implementation(libs.coil.compose)
    implementation(libs.androidx.compose.material.icons.extended)
}
