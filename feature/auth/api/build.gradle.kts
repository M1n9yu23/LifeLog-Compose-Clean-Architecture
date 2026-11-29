plugins {
    alias(libs.plugins.convention.jvm.library)
    `java-test-fixtures`
}

dependencies {
    // Outcome, RootError and Flow appear in this module's public signatures.
    api(project(":core:domain"))
    api(libs.kotlinx.coroutines.core)
}
