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

import org.gradle.api.Project
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

/**
 * Java and Kotlin must agree on the JVM target, so this is always paired with compileOptions.
 *
 * The Kotlin module name is derived from the project path: several modules share a simple name
 * (`api`, `data`, `domain`, `presentation`), and identical names would produce clashing
 * `META-INF/<name>.kotlin_module` entries when the app packages them together.
 */
internal fun Project.configureKotlin() {
    val uniqueModuleName = path.removePrefix(":").replace(":", "-")
    tasks.withType<KotlinCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
            moduleName.set(uniqueModuleName)
        }
    }
}
