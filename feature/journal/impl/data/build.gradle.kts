plugins {
    alias(libs.plugins.convention.android.library)
    alias(libs.plugins.convention.hilt)
    alias(libs.plugins.convention.room)
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":feature:journal:impl:domain"))

    implementation(libs.hanfts)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.timber)

    androidTestImplementation(libs.assertk)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
