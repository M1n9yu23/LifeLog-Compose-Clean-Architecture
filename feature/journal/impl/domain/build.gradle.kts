plugins {
    alias(libs.plugins.convention.jvm.library)
}

dependencies {
    // Outcome, DataError and Flow appear in the repository's signatures.
    api(project(":core:domain"))
    api(libs.kotlinx.coroutines.core)
}
