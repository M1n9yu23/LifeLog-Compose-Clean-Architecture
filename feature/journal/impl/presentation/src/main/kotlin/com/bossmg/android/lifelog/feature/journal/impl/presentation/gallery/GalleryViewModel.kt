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
package com.bossmg.android.lifelog.feature.journal.impl.presentation.gallery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.presentation.UiText
import com.bossmg.android.lifelog.core.presentation.toUiText
import com.bossmg.android.lifelog.feature.journal.impl.domain.repository.JournalEntryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
internal class GalleryViewModel @Inject constructor(
    repository: JournalEntryRepository,
) : ViewModel() {
    private val userMessage = MutableStateFlow<UiText?>(null)

    // A photo attached to several entries is shown once; the URI is also the grid item's key.
    private val photoUris: Flow<List<String>> =
        repository
            .observePhotoUris()
            .map { it.distinct() }
            .catch {
                emit(emptyList())
                userMessage.value = DataError.Local.UNKNOWN.toUiText()
            }

    val state: StateFlow<GalleryState> =
        combine(photoUris, userMessage) { photoUris, message ->
            GalleryState(isLoading = false, photoUris = photoUris, userMessage = message)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GalleryState())

    fun onAction(action: GalleryAction) {
        when (action) {
            GalleryAction.OnMessageShown -> userMessage.value = null
        }
    }
}
