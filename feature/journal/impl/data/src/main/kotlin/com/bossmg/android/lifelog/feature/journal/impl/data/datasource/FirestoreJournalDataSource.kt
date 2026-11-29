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
package com.bossmg.android.lifelog.feature.journal.impl.data.datasource

import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.EmptyOutcome
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.feature.journal.impl.data.dto.DeletedJournalEntryDocument
import com.bossmg.android.lifelog.feature.journal.impl.data.dto.JournalEntryDocument
import com.bossmg.android.lifelog.feature.journal.impl.data.mapper.toNetworkError
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import javax.inject.Inject

/**
 * [RemoteJournalDataSource] on Firestore, at the paths the existing app used:
 * `users/{userId}/lifelogs/{id}` and the tombstones at `users/{userId}/deleted_lifelogs/{id}`.
 *
 * A write commits once the server has it, so it waits for a connection. Writes go out in batches
 * within Firestore's limit; a failure after some batches committed leaves those in place, which a
 * retry repeats harmlessly.
 */
internal class FirestoreJournalDataSource @Inject constructor(
    private val firestore: FirebaseFirestore,
) : RemoteJournalDataSource {
    override suspend fun upsertEntries(
        userId: String,
        entries: List<JournalEntryDocument>,
    ): EmptyOutcome<DataError.Network> =
        firestoreCall {
            val collection = entries(userId)
            entries.inWriteBatches(writesPerItem = 1).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { entry -> batch.set(collection.document(entry.id), entry.toFields()) }
                batch.commit().await()
            }
        }

    override suspend fun deleteEntries(
        userId: String,
        ids: List<String>,
        deletedAt: Long,
    ): EmptyOutcome<DataError.Network> =
        firestoreCall {
            val collection = entries(userId)
            val tombstones = deletedEntries(userId)
            // Two writes per id: the entry's removal and its tombstone.
            ids.inWriteBatches(writesPerItem = 2).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { id ->
                    batch.delete(collection.document(id))
                    batch.set(tombstones.document(id), DeletedJournalEntryDocument(id, deletedAt).toFields())
                }
                batch.commit().await()
            }
        }

    override suspend fun getAllEntries(userId: String): Outcome<List<JournalEntryDocument>, DataError.Network> =
        firestoreCall { entries(userId).get(Source.SERVER).await().toEntries() }

    override suspend fun getEntriesChangedSince(
        userId: String,
        since: Long,
    ): Outcome<List<JournalEntryDocument>, DataError.Network> =
        firestoreCall {
            entries(userId)
                .whereGreaterThan(JournalEntryDocument.FIELD_UPDATED_AT, since)
                .get(Source.SERVER)
                .await()
                .toEntries()
        }

    override suspend fun getDeletedEntryIdsSince(userId: String, since: Long): Outcome<List<String>, DataError.Network> =
        firestoreCall {
            deletedEntries(userId)
                .whereGreaterThan(DeletedJournalEntryDocument.FIELD_DELETED_AT, since)
                .get(Source.SERVER)
                .await()
                .documents
                .mapNotNull { snapshot -> snapshot.data?.let(DeletedJournalEntryDocument::fromFields)?.id }
        }

    private fun QuerySnapshot.toEntries(): List<JournalEntryDocument> =
        documents.mapNotNull { snapshot -> snapshot.data?.let(JournalEntryDocument::fromFields) }

    private fun user(userId: String) = firestore.collection(USERS).document(userId)

    private fun entries(userId: String): CollectionReference = user(userId).collection(JournalEntryDocument.COLLECTION)

    private fun deletedEntries(userId: String): CollectionReference =
        user(userId).collection(DeletedJournalEntryDocument.COLLECTION)

    private suspend inline fun <T> firestoreCall(block: () -> T): Outcome<T, DataError.Network> =
        try {
            Outcome.Success(block())
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            val error = e.toNetworkError()
            // The exception's message can carry document paths and server text: log its type only.
            Timber.w("Journal cloud call failed: %s (%s)", error, e::class.simpleName)
            Outcome.Failure(error)
        }

    private companion object {
        const val USERS = "users"
    }
}

/** Firestore commits at most 500 writes in one batch. */
private const val MAX_WRITES_PER_BATCH = 500

/** [this] split into the batches Firestore accepts, when each item takes [writesPerItem] writes. */
internal fun <T> List<T>.inWriteBatches(writesPerItem: Int): List<List<T>> = chunked(MAX_WRITES_PER_BATCH / writesPerItem)
