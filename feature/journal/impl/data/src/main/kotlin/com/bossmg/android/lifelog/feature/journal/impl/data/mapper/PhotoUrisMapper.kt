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
package com.bossmg.android.lifelog.feature.journal.impl.data.mapper

import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import timber.log.Timber

private val photoUrisSerializer = ListSerializer(String.serializer())

/** The column value for a list of photo URIs: a JSON array, safe for any character in a URI. */
internal fun List<String>.toPhotoUrisColumn(): String = Json.encodeToString(photoUrisSerializer, this)

/** The photo URIs stored in a column; an unreadable value reads as no photos rather than failing the row. */
internal fun String.toPhotoUris(): List<String> =
    if (isBlank()) {
        emptyList()
    } else {
        try {
            Json.decodeFromString(photoUrisSerializer, this)
        } catch (e: SerializationException) {
            Timber.w("Unreadable photo URI column: %s", e::class.simpleName)
            emptyList()
        } catch (e: IllegalArgumentException) {
            Timber.w("Unreadable photo URI column: %s", e::class.simpleName)
            emptyList()
        }
    }
