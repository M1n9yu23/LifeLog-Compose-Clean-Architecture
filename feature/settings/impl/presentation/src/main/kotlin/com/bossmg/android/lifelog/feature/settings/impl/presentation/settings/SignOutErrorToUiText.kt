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

import com.bossmg.android.lifelog.core.presentation.UiText
import com.bossmg.android.lifelog.feature.settings.impl.domain.error.SignOutError
import com.bossmg.android.lifelog.feature.settings.impl.presentation.R

internal fun SignOutError.toUiText(): UiText =
    when (this) {
        SignOutError.UPLOAD_FAILED -> UiText.StringResource(R.string.settings_error_sign_out_upload_failed)
        SignOutError.UPLOAD_TIMED_OUT -> UiText.StringResource(R.string.settings_error_sign_out_upload_timed_out)
        SignOutError.CLEAR_FAILED -> UiText.StringResource(R.string.settings_error_sign_out_clear_failed)
    }
