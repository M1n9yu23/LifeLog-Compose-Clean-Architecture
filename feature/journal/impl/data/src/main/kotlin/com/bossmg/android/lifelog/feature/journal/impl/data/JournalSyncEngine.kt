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

import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.EmptyOutcome
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.core.domain.asEmptyOutcome
import com.bossmg.android.lifelog.core.domain.flatMap
import com.bossmg.android.lifelog.core.domain.getOrNull
import com.bossmg.android.lifelog.core.domain.map
import com.bossmg.android.lifelog.core.domain.onFailure
import com.bossmg.android.lifelog.core.domain.onSuccess
import com.bossmg.android.lifelog.feature.auth.api.Session
import com.bossmg.android.lifelog.feature.auth.api.SessionObserver
import com.bossmg.android.lifelog.feature.journal.api.JournalCommands
import com.bossmg.android.lifelog.feature.journal.impl.data.datasource.RemoteJournalDataSource
import com.bossmg.android.lifelog.feature.journal.impl.data.datasource.RoomJournalDataSource
import com.bossmg.android.lifelog.feature.journal.impl.data.dto.JournalEntryDocument
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.JournalEntryEntity
import com.bossmg.android.lifelog.feature.journal.impl.data.mapper.toDocument
import com.bossmg.android.lifelog.feature.journal.impl.data.mapper.toSyncedEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Brings the journal on this device in line with the signed-in user's cloud copy. The background
 * sync and Settings both call it, and every operation holds one lock, so a sync, a push before
 * signing out and the wipe after it never interleave.
 *
 * Conflicts are resolved as the existing app did: a row changed on this device and not yet pushed
 * (dirty) is never overwritten or removed by a pull; otherwise the cloud copy wins. Saving an entry
 * does not take this engine's lock, so the database checks for a dirty row in the same transaction
 * that writes the pull: an edit saved while a pull runs is kept as well. Photos stay on
 * the device: a pulled entry keeps the photos this device already had for it.
 *
 * While nobody is signed in, [syncNow] and [pushPendingChanges] succeed without doing anything:
 * there is no cloud copy to talk to, and local changes stay dirty until someone signs in.
 */
@Singleton
internal class JournalSyncEngine @Inject constructor(
    private val sessionObserver: SessionObserver,
    private val local: RoomJournalDataSource,
    private val remote: RemoteJournalDataSource,
    private val imageUriAccess: ImageUriAccess,
    private val clock: Clock,
) : JournalCommands {
    private val mutex = Mutex()

    override suspend fun syncNow(): EmptyOutcome<DataError> =
        mutex.withLock {
            val userId = signedInUserId() ?: return@withLock Outcome.Success(Unit)
            push(userId)
                .flatMap { pull(userId) }
                .onFailure { error -> Timber.w("Journal sync failed: %s", error) }
        }

    override suspend fun pushPendingChanges(): EmptyOutcome<DataError> =
        mutex.withLock {
            val userId = signedInUserId() ?: return@withLock Outcome.Success(Unit)
            push(userId).onFailure { error -> Timber.w("Journal push failed: %s", error) }
        }

    override suspend fun clearLocalData(): EmptyOutcome<DataError.Local> =
        mutex.withLock {
            // Read before the wipe: afterwards nothing tells which photos the entries held. If the
            // read fails the wipe still runs; leaving another user's entries is worse than
            // keeping a few photo permissions.
            val photoUris =
                buildSet {
                    local.referencedPhotoUris().getOrNull()?.let(::addAll)
                    local.deletedUnsyncedRows().getOrNull()?.forEach { addAll(it.photoUris) }
                }
            local
                .clearAll()
                .onSuccess { imageUriAccess.release(photoUris) }
                .onFailure { error -> Timber.w("Clearing the journal failed: %s", error) }
        }

    private suspend fun signedInUserId(): String? = (sessionObserver.session.first() as? Session.SignedIn)?.user?.id

    /** Deletions first, so an entry deleted here is gone from the cloud before anything else is pushed. */
    private suspend fun push(userId: String): EmptyOutcome<DataError> = pushDeletions(userId).flatMap { pushChanges(userId) }

    private suspend fun pushDeletions(userId: String): EmptyOutcome<DataError> {
        val deleted =
            when (val rows = local.deletedUnsyncedRows()) {
                is Outcome.Failure -> return rows
                is Outcome.Success -> rows.data
            }
        if (deleted.isEmpty()) return Outcome.Success(Unit)
        val ids = deleted.map { it.id }
        return remote
            .deleteEntries(userId, ids, deletedAt = clock.millis())
            .flatMap { hardDelete(deleted) }
    }

    private suspend fun pushChanges(userId: String): EmptyOutcome<DataError> {
        val changed =
            when (val rows = local.unsyncedRows()) {
                is Outcome.Failure -> return rows
                is Outcome.Success -> rows.data
            }
        if (changed.isEmpty()) return Outcome.Success(Unit)
        return remote
            .upsertEntries(userId, changed.map { it.toDocument() })
            // A row edited again while the push ran keeps its newer change dirty.
            .flatMap { local.markSynced(changed) }
    }

    /**
     * Without a watermark for [userId] (first sync on this device, or after [clearLocalData]) the
     * whole cloud copy is pulled; otherwise only what changed since the watermark, less a margin
     * for clock differences between devices. The watermark moves only when the pull succeeded.
     */
    private suspend fun pull(userId: String): EmptyOutcome<DataError> {
        val watermark =
            when (val stored = local.lastSyncedAt(userId)) {
                is Outcome.Failure -> return stored
                is Outcome.Success -> stored.data
            }
        // Taken before reading the cloud, so a change pushed elsewhere during the pull is pulled next time.
        val pulledAt = clock.millis()
        val pulled = if (watermark == null) fullPull(userId) else incrementalPull(userId, since = watermark - CLOCK_SKEW_MARGIN_MS)
        return pulled.flatMap { local.setLastSyncedAt(userId, pulledAt) }
    }

    private suspend fun fullPull(userId: String): EmptyOutcome<DataError> {
        val documents =
            when (val all = remote.getAllEntries(userId)) {
                is Outcome.Failure -> return all
                is Outcome.Success -> all.data
            }
        val synced =
            when (val rows = syncedRowsById()) {
                is Outcome.Failure -> return rows
                is Outcome.Success -> rows.data
            }
        val remoteIds = documents.mapTo(HashSet()) { it.id }
        // Synced rows the cloud no longer has were deleted on another device.
        val missing = synced.values.filter { it.id !in remoteIds }
        return store(documents, synced).flatMap { removeDeletedElsewhere(missing) }
    }

    private suspend fun incrementalPull(userId: String, since: Long): EmptyOutcome<DataError> {
        val documents =
            when (val changed = remote.getEntriesChangedSince(userId, since)) {
                is Outcome.Failure -> return changed
                is Outcome.Success -> changed.data
            }
        val deletedIds =
            when (val deleted = remote.getDeletedEntryIdsSince(userId, since)) {
                is Outcome.Failure -> return deleted
                is Outcome.Success -> deleted.data
            }
        val synced =
            when (val rows = syncedRowsById()) {
                is Outcome.Failure -> return rows
                is Outcome.Success -> rows.data
            }
        // Only a synced row can be removed by a tombstone; a dirty one is pushed again instead.
        val deleted = deletedIds.mapNotNull { synced[it] }
        return store(documents, synced).flatMap { removeDeletedElsewhere(deleted) }
    }

    /**
     * Stores the pulled [documents], keeping the photos this device has for them. The data source
     * skips every row that is dirty when it writes, including one saved after [synced] was read.
     * A row that is not dirty then has not changed since [synced] was read (only this engine,
     * under its lock, marks a row synced), so its photos in [synced] are current.
     */
    private suspend fun store(
        documents: List<JournalEntryDocument>,
        synced: Map<String, JournalEntryEntity>,
    ): EmptyOutcome<DataError.Local> =
        local.upsertPulledRows(documents.map { it.toSyncedEntity(photoUris = synced[it.id]?.photoUris.orEmpty()) })

    /**
     * Removes [rows] deleted on another device unless they became dirty since they were read, and
     * releases the photo permissions of the removed rows that no remaining entry uses.
     */
    private suspend fun removeDeletedElsewhere(rows: List<JournalEntryEntity>): EmptyOutcome<DataError.Local> {
        if (rows.isEmpty()) return Outcome.Success(Unit)
        return local
            .hardDeleteSynced(rows.map { it.id })
            .onSuccess { removed -> releaseUnreferenced(rows.filter { it.id in removed }.flatMap { it.photoUris }) }
            .asEmptyOutcome()
    }

    /** Removes [rows] for good and releases the photo permissions no remaining entry uses. */
    private suspend fun hardDelete(rows: List<JournalEntryEntity>): EmptyOutcome<DataError.Local> {
        if (rows.isEmpty()) return Outcome.Success(Unit)
        return local
            .hardDelete(rows.map { it.id })
            .onSuccess { releaseUnreferenced(rows.flatMap { it.photoUris }) }
    }

    private suspend fun releaseUnreferenced(uris: List<String>) {
        if (uris.isEmpty()) return
        // Without the references, keep every permission: an unused one costs nothing, a wrongly
        // released one leaves an entry with a photo it can no longer show.
        val referenced = local.referencedPhotoUris().getOrNull() ?: return
        imageUriAccess.release(uris.filterNot { it in referenced }.distinct())
    }

    /** The rows a pull may replace or remove, by id. */
    private suspend fun syncedRowsById(): Outcome<Map<String, JournalEntryEntity>, DataError.Local> =
        local.syncedRows().map { rows -> rows.associateBy { it.id } }

    private companion object {
        /** How far an incremental pull reaches back before the watermark, for clocks that differ between devices. */
        const val CLOCK_SKEW_MARGIN_MS = 60_000L
    }
}
