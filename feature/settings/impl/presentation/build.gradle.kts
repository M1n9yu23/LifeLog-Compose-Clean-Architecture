plugins {
    alias(libs.plugins.convention.android.feature)
}

dependencies {
    implementation(project(":feature:auth:api"))
    implementation(project(":feature:journal:api"))
    implementation(project(":feature:reminder:api"))
    implementation(project(":feature:settings:api"))
    implementation(project(":feature:settings:impl:domain"))

    implementation(libs.androidx.activity.compose)
    // The account picker. Its provider for devices below API 34 comes with the auth feature.
    implementation(libs.androidx.credentials)
    implementation(libs.googleid)
    implementation(libs.timber)

    testImplementation(testFixtures(project(":feature:auth:api")))
    testImplementation(testFixtures(project(":feature:journal:api")))
}
