plugins {
    alias(libs.plugins.convention.android.library.compose)
    alias(libs.plugins.convention.hilt)
}

android {
    namespace = "com.bossmg.android.memo"
}

dependencies {
    implementation(project(":legacy:core:domain"))
    implementation(project(":legacy:core:designsystem"))
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.compose)
    implementation(libs.accompanist.permissions)
    implementation(libs.coil.compose)

    testImplementation(project(":legacy:core:testing"))
    testImplementation(libs.junit4)
    testRuntimeOnly(libs.junit.vintage.engine)
}
