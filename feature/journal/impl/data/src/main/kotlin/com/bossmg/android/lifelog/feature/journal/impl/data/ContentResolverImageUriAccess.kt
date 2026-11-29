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

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import com.bossmg.android.lifelog.core.domain.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

/** [ImageUriAccess] through the persisted URI permissions of the [ContentResolver]. */
internal class ContentResolverImageUriAccess @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) : ImageUriAccess {
    private val resolver: ContentResolver get() = context.contentResolver

    override suspend fun retain(uris: Collection<String>) {
        val candidates = uris.distinct().map(Uri::parse).filter { it.mayCarryGrant() }
        if (candidates.isEmpty()) return
        withContext(io) {
            candidates.forEach { uri ->
                try {
                    resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (e: SecurityException) {
                    // The URI came without a persistable grant; it stays readable for as long as it is.
                    Timber.w("No persistable permission for a photo URI: %s", e::class.simpleName)
                }
            }
        }
    }

    override suspend fun release(uris: Collection<String>) {
        if (uris.isEmpty()) return
        withContext(io) {
            val held = resolver.persistedUriPermissions.mapTo(HashSet()) { it.uri }
            uris.distinct().map(Uri::parse).filter { it in held }.forEach { uri ->
                try {
                    resolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (e: SecurityException) {
                    Timber.w("Releasing a photo URI permission failed: %s", e::class.simpleName)
                }
            }
        }
    }

    /**
     * Whether [this] can carry a grant to persist. The app's own files and the MediaStore items it
     * inserted itself (camera captures) are readable without one; photo picker URIs share the
     * MediaStore authority but sit under a `picker` path.
     */
    private fun Uri.mayCarryGrant(): Boolean {
        if (scheme != ContentResolver.SCHEME_CONTENT) return false
        val authority = authority ?: return false
        if (authority.startsWith(context.packageName)) return false
        if (authority == MediaStore.AUTHORITY) return pathSegments.firstOrNull()?.startsWith("picker") == true
        return true
    }
}
