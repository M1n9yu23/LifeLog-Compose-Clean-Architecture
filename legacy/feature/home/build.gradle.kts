plugins {
    alias(libs.plugins.convention.android.library.compose)
    alias(libs.plugins.convention.hilt)
}

android {
    namespace = "com.bossmg.android.home"
}

dependencies {
    implementation(project(":legacy:core:common"))
    implementation(project(":legacy:core:domain"))
    implementation(project(":legacy:core:designsystem"))
    implementation(project(":legacy:core:model"))
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.coil.compose)

    testImplementation(project(":legacy:core:testing"))
    testImplementation(libs.junit4)
    testRuntimeOnly(libs.junit.vintage.engine)
}
