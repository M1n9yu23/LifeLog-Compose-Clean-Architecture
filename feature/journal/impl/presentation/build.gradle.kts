plugins {
    alias(libs.plugins.convention.android.feature)
}

dependencies {
    implementation(project(":feature:journal:api"))
    implementation(project(":feature:journal:impl:domain"))

    implementation(libs.coil.compose)
}
