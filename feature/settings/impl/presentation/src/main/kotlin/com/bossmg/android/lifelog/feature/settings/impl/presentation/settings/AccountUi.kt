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
package com.bossmg.android.lifelog.feature.settings.impl.presentation.settings

import androidx.compose.runtime.Immutable
import com.bossmg.android.lifelog.feature.auth.api.Session

/** The account section of the settings. */
@Immutable
internal sealed interface AccountUi {
    /** The session has not been read yet; showing "sign in" now could be wrong. */
    data object Loading : AccountUi

    data object SignedOut : AccountUi

    /**
     * @property name what identifies the account: its display name, or its email without one.
     * @property email shown under [name], only when [name] is not already the email.
     */
    data class SignedIn(
        val name: String,
        val email: String?,
    ) : AccountUi
}

internal fun Session.toAccountUi(): AccountUi =
    when (this) {
        Session.SignedOut -> {
            AccountUi.SignedOut
        }

        is Session.SignedIn -> {
            val displayName = user.displayName?.takeIf { it.isNotBlank() }
            AccountUi.SignedIn(
                name = displayName ?: user.email.orEmpty(),
                email = user.email.takeIf { displayName != null },
            )
        }
    }
