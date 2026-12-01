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

import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.presentation.UiText
import com.bossmg.android.lifelog.core.presentation.toUiText
import com.bossmg.android.lifelog.feature.settings.impl.domain.error.SignInError
import com.bossmg.android.lifelog.feature.settings.impl.presentation.R

internal fun SignInError.toUiText(): UiText =
    when (this) {
        SignInError.NO_INTERNET -> DataError.Network.NO_INTERNET.toUiText()
        SignInError.INVALID_CREDENTIAL -> UiText.StringResource(R.string.settings_error_sign_in_invalid_credential)
        SignInError.TOO_MANY_REQUESTS -> UiText.StringResource(R.string.settings_error_sign_in_too_many_requests)
        SignInError.UNKNOWN -> UiText.StringResource(R.string.settings_error_sign_in_failed)
        SignInError.RESTORE_FAILED -> UiText.StringResource(R.string.settings_error_restore_failed)
    }
