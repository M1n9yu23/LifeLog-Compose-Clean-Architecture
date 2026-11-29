plugins {
    alias(libs.plugins.convention.android.library)
    alias(libs.plugins.convention.hilt)
}

android {
    namespace = "com.bossmg.android.sync"
}

dependencies {
    implementation(project(":legacy:core:common"))
    implementation(project(":legacy:core:domain"))
    implementation(project(":legacy:core:data"))
    implementation(project(":legacy:auth"))
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
}
