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
package com.bossmg.android.lifelog.core.presentation.permissions

import android.Manifest
import android.os.Build

/**
 * The manifest strings behind a [Permission].
 *
 * An empty list means the capability is not runtime-gated on this API level, and callers treat
 * it as granted instead of launching an empty request.
 */
internal fun Permission.toManifestPermissions(): List<String> =
    when (this) {
        Permission.NOTIFICATIONS -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                listOf(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                emptyList()
            }
        }

        Permission.CAMERA -> {
            listOf(Manifest.permission.CAMERA)
        }
    }
