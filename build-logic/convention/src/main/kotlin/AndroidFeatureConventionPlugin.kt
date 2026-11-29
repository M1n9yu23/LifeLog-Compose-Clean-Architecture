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
import com.bossmg.android.lifelog.convention.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * For feature:<name>:impl:presentation.
 *
 * The app uses Navigation 2: a feature contributes its destinations through a NavGraphBuilder
 * extension, so navigation-compose is part of the module's public signature and is exposed as `api`.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(AndroidLibraryComposeConventionPlugin::class.java)
            pluginManager.apply(HiltConventionPlugin::class.java)

            dependencies {
                "implementation"(project(":core:presentation"))
                "implementation"(project(":core:designsystem"))
                "api"(libs.findLibrary("androidx-navigation-compose").get())

                "implementation"(libs.findLibrary("androidx-hilt-lifecycle-viewmodel-compose").get())
                "implementation"(libs.findLibrary("androidx-lifecycle-viewmodel-compose").get())
                "implementation"(libs.findLibrary("androidx-lifecycle-runtime-compose").get())
            }
        }
    }
}
