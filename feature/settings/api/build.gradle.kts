plugins {
    alias(libs.plugins.convention.jvm.library)
}

dependencies {
    // The route is @Serializable and AppearanceObserver exposes a Flow.
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.core)
}
