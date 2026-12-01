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
package com.bossmg.android.lifelog.feature.journal.impl.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.isEmpty
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ContentResolverImageUriAccessTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val access = ContentResolverImageUriAccess(context, Dispatchers.IO)

    // None of these carries a grant this test process received, so nothing can be persisted.
    private val uris =
        listOf(
            "content://media/picker/0/com.android.providers.media.photopicker/media/1",
            "content://com.android.externalstorage.documents/document/primary%3ADCIM%2Fa.jpg",
            "content://media/external/images/media/1",
            "content://${context.packageName}.fileprovider/images/a.jpg",
            "file:///sdcard/a.jpg",
            "not a uri",
        )

    @Test
    fun retain_urisWithoutGrant_skipsThemWithoutThrowing() =
        runTest {
            access.retain(uris)

            assertThat(context.contentResolver.persistedUriPermissions).isEmpty()
        }

    @Test
    fun release_urisNotHeld_doesNotThrow() =
        runTest {
            access.release(uris)

            assertThat(context.contentResolver.persistedUriPermissions).isEmpty()
        }
}
