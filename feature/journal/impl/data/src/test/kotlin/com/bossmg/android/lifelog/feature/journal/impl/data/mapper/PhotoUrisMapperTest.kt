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

import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test

class PhotoUrisMapperTest {
    @Test
    fun toPhotoUrisColumn_empty_isEmptyJsonArray() {
        // The photo URI query skips rows whose column is exactly this value.
        assertThat(emptyList<String>().toPhotoUrisColumn()).isEqualTo("[]")
    }

    @Test
    fun roundTrip_empty_staysEmpty() {
        assertThat(emptyList<String>().toPhotoUrisColumn().toPhotoUris()).isEmpty()
    }

    @Test
    fun roundTrip_one_keepsIt() {
        val uris = listOf("content://media/picker/0/com.android.providers.media.photopicker/media/1000000034")

        assertThat(uris.toPhotoUrisColumn().toPhotoUris()).isEqualTo(uris)
    }

    @Test
    fun roundTrip_many_keepsThemInOrder() {
        val uris = listOf("content://a/3", "content://a/1", "content://a/2")

        assertThat(uris.toPhotoUrisColumn().toPhotoUris()).isEqualTo(uris)
    }

    @Test
    fun roundTrip_separatorLikeCharacters_keepsEachUriWhole() {
        val uris =
            listOf(
                "content://provider/a|b",
                "content://provider/c,d",
                "content://provider/\"quoted\"/[brackets]",
                "content://provider/%7C%2C",
                "content://provider/사진 1.jpg",
            )

        assertThat(uris.toPhotoUrisColumn().toPhotoUris()).isEqualTo(uris)
    }

    @Test
    fun roundTrip_duplicateUris_keepsBoth() {
        val uris = listOf("content://a/1", "content://a/1")

        assertThat(uris.toPhotoUrisColumn().toPhotoUris()).isEqualTo(uris)
    }

    @Test
    fun toPhotoUris_blankColumn_readsAsNoPhotos() {
        assertThat("".toPhotoUris()).isEmpty()
        assertThat("  ".toPhotoUris()).isEmpty()
    }

    @Test
    fun toPhotoUris_malformedColumn_readsAsNoPhotos() {
        assertThat("content://a/1|content://a/2".toPhotoUris()).isEmpty()
        assertThat("[\"content://a/1\"".toPhotoUris()).isEmpty()
        assertThat("{\"uri\":1}".toPhotoUris()).isEmpty()
        assertThat("[1, 2]".toPhotoUris()).isEmpty()
    }
}
