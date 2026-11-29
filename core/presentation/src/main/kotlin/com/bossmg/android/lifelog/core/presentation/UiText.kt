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
package com.bossmg.android.lifelog.core.presentation

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource

/**
 * A user-facing string that comes from, or could come from, a string resource.
 *
 * ViewModels put it in screen state instead of a resolved `String`, so the text follows a locale
 * change and tests can compare it structurally.
 */
@Immutable
sealed interface UiText {
    /** A value that is always dynamic, such as a user's name. */
    @Immutable
    data class DynamicString(val value: String) : UiText

    /** A string resource with its format arguments; a `List`, so equal messages compare equal. */
    @Immutable
    data class StringResource(
        @StringRes val id: Int,
        val args: List<Any> = emptyList(),
    ) : UiText

    /** Resolves the text inside composition, recomposing on a locale change. */
    @Composable
    fun asString(): String =
        when (this) {
            is DynamicString -> value
            is StringResource -> stringResource(id, *args.toTypedArray())
        }

    /** Resolves the text outside composition: snackbar effects, notifications, workers. */
    fun resolve(context: Context): String =
        when (this) {
            is DynamicString -> value
            is StringResource -> context.getString(id, *args.toTypedArray())
        }
}
