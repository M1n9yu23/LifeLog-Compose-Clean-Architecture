plugins {
    alias(libs.plugins.convention.android.library)
}

android {
    namespace = "com.bossmg.android.testing"
}

dependencies {
    implementation(project(":legacy:core:domain"))

    implementation(libs.androidx.test.runner)
    implementation(libs.hilt.android.testing)
    implementation(libs.junit4)
    implementation(libs.mockk)
    implementation(libs.kotlinx.coroutines.test)
}
