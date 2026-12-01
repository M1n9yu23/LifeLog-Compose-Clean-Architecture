plugins {
    alias(libs.plugins.convention.android.library)
    alias(libs.plugins.convention.hilt)
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":feature:settings:api"))
    implementation(project(":feature:settings:impl:domain"))

    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.timber)
}
