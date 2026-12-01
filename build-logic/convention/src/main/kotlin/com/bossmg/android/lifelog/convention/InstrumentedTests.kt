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
package com.bossmg.android.lifelog.convention

import com.android.build.api.variant.LibraryAndroidComponentsExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * Device tests for any Android module.
 * - A library without src/androidTest gets no test APK, so connectedAndroidTest does not install
 *   an empty one that crashes for lack of a runner.
 * - espresso-core is pinned: Compose's ui-test pulls an older one that fails on API 36+ devices.
 */
internal fun Project.configureInstrumentedTests() {
    pluginManager.withPlugin("com.android.library") {
        extensions.configure<LibraryAndroidComponentsExtension> {
            beforeVariants { variant ->
                variant.androidTest.enable = variant.androidTest.enable &&
                    projectDir.resolve("src/androidTest").exists()
            }
        }
    }
    dependencies {
        "androidTestImplementation"(libs.findLibrary("androidx-test-runner").get())
        "androidTestImplementation"(libs.findLibrary("androidx-test-ext-junit").get())
        "androidTestImplementation"(libs.findLibrary("androidx-test-espresso-core").get())
    }
}
