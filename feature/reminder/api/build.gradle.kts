plugins {
    alias(libs.plugins.convention.jvm.library)
}

dependencies {
    // ReminderSettings exposes a Flow, so coroutines are part of this module's public surface.
    api(libs.kotlinx.coroutines.core)
}
