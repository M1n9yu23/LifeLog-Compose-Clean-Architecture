plugins {
    alias(libs.plugins.convention.android.library)
    alias(libs.plugins.convention.hilt)
    alias(libs.plugins.convention.room)
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":feature:auth:api"))
    implementation(project(":feature:journal:api"))
    implementation(project(":feature:journal:impl:domain"))

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.hanfts)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.timber)

    testImplementation(testFixtures(project(":feature:auth:api")))

    androidTestImplementation(libs.assertk)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
