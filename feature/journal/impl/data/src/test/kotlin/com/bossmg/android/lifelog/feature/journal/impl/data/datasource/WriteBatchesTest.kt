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

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test

class WriteBatchesTest {
    @Test
    fun inWriteBatches_empty_hasNoBatch() {
        assertThat(emptyList<Int>().inWriteBatches(writesPerItem = 1)).isEmpty()
    }

    @Test
    fun inWriteBatches_oneWriteEachAtTheLimit_isOneBatch() {
        assertThat(List(500) { it }.inWriteBatches(writesPerItem = 1).map { it.size }).containsExactly(500)
    }

    @Test
    fun inWriteBatches_600UpsertsOfOneWrite_isTwoBatchesOfAtMost500() {
        assertThat(List(600) { it }.inWriteBatches(writesPerItem = 1).map { it.size }).containsExactly(500, 100)
    }

    @Test
    fun inWriteBatches_300DeletionsOfTwoWrites_isTwoBatchesOfAtMost250() {
        assertThat(List(300) { it }.inWriteBatches(writesPerItem = 2).map { it.size }).containsExactly(250, 50)
    }

    @Test
    fun inWriteBatches_items_keepsEveryItemInOrder() {
        val items = List(501) { it }

        assertThat(items.inWriteBatches(writesPerItem = 1).flatten()).isEqualTo(items)
    }
}
