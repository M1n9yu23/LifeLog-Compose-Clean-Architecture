plugins {
    alias(libs.plugins.convention.android.library.compose)
}

dependencies {
    api(project(":core:domain"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
}
