/*
 * Copyright 2026 MinGyu
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
import com.android.build.api.dsl.ApplicationExtension
import com.bossmg.android.lifelog.convention.ROOT_PACKAGE
import com.bossmg.android.lifelog.convention.catalogVersion
import com.bossmg.android.lifelog.convention.catalogVersionInt
import com.bossmg.android.lifelog.convention.configureInstrumentedTests
import com.bossmg.android.lifelog.convention.configureKotlin
import com.bossmg.android.lifelog.convention.configureUnitTests
import com.bossmg.android.lifelog.convention.libs
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")
            pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")

            extensions.configure<ApplicationExtension> {
                namespace = ROOT_PACKAGE
                compileSdk = catalogVersionInt("projectCompileSdkVersion")
                compileSdkMinor = catalogVersionInt("projectCompileSdkMinorVersion")
                defaultConfig.apply {
                    applicationId = catalogVersion("projectApplicationId")
                    minSdk = catalogVersionInt("projectMinSdkVersion")
                    targetSdk = catalogVersionInt("projectTargetSdkVersion")
                    versionCode = catalogVersionInt("projectVersionCode")
                    versionName = catalogVersion("projectVersionName")
                    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                }
                // Off by default since AGP 8.0.
                buildFeatures.buildConfig = true
                buildTypes.getByName("release").apply {
                    isMinifyEnabled = true
                    isShrinkResources = true
                    proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
                }
                compileOptions.sourceCompatibility = JavaVersion.VERSION_17
                compileOptions.targetCompatibility = JavaVersion.VERSION_17
                packaging.resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
            }
            configureKotlin()
            configureUnitTests()
            configureInstrumentedTests()

            dependencies {
                "implementation"(libs.findLibrary("kotlinx-coroutines-core").get())
            }
        }
    }
}
