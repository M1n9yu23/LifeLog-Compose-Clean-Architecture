plugins {
    alias(libs.plugins.convention.android.library.compose)
}

dependencies {
    api(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.core.ktx)
}
