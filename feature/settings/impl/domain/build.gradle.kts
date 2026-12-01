plugins {
    alias(libs.plugins.convention.jvm.library)
    alias(libs.plugins.convention.hilt)
}

dependencies {
    // Outcome, DataError, Flow, ThemePreference and GoogleIdToken appear in the repository's and
    // the use cases' signatures.
    api(project(":core:domain"))
    api(project(":feature:auth:api"))
    api(project(":feature:settings:api"))
    api(libs.kotlinx.coroutines.core)
    implementation(project(":feature:journal:api"))

    testImplementation(testFixtures(project(":feature:auth:api")))
    testImplementation(testFixtures(project(":feature:journal:api")))
}
