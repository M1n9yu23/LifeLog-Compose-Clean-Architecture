plugins {
    alias(libs.plugins.convention.android.library)
    alias(libs.plugins.convention.hilt)
}

dependencies {
    // Outcome and RootError, and the SurfaceRequest and LifecycleOwner, appear in CameraSession.
    api(project(":core:domain"))
    api(libs.androidx.camera.core)

    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.core.ktx)
    implementation(libs.timber)
}
