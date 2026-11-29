plugins {
    alias(libs.plugins.convention.android.library)
    alias(libs.plugins.convention.hilt)
    alias(libs.plugins.convention.room)
}

android {
    namespace = "com.bossmg.android.data"

    sourceSets {
        getByName("androidTest").assets.directories += "$projectDir/schemas"
    }
}

dependencies {
    implementation(project(":legacy:core:common"))
    implementation(project(":legacy:core:domain"))
    implementation(libs.hanfts)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.appcompat)

    testImplementation(libs.junit4)
    testRuntimeOnly(libs.junit.vintage.engine)

    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.room.testing)
}
