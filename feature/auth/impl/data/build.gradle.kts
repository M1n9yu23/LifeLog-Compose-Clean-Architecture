plugins {
    alias(libs.plugins.convention.android.library)
    alias(libs.plugins.convention.hilt)
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":feature:auth:api"))

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.androidx.credentials)
    // The Credential Manager provider for devices below API 34. No code here references it, but
    // clearing the credential state (and the account picker on the sign-in screen) needs it.
    runtimeOnly(libs.androidx.credentials.play.services.auth)
    implementation(libs.timber)
}
