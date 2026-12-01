plugins {
    alias(libs.plugins.convention.jvm.library)
    `java-test-fixtures`
}

dependencies {
    // Routes are @Serializable; Outcome, DataError and Flow appear in the contracts.
    api(project(":core:domain"))
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.core)
}
