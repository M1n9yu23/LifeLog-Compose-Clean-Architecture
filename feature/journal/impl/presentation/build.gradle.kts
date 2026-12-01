plugins {
    alias(libs.plugins.convention.android.feature)
}

dependencies {
    implementation(project(":core:camera"))
    implementation(project(":feature:journal:api"))
    implementation(project(":feature:journal:impl:domain"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.camera.compose)
    implementation(libs.coil.compose)

    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    // Declares the activity the compose test rule hosts its content in; the test APK of a
    // library is also the app under test, so it does not need to reach the app's debug build.
    androidTestImplementation(libs.androidx.compose.ui.test.manifest)
    androidTestImplementation(libs.androidx.test.rules)
}
