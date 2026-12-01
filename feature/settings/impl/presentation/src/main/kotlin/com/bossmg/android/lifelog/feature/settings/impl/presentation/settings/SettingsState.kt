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
import com.bossmg.android.lifelog.core.presentation.UiText
import com.bossmg.android.lifelog.core.presentation.permissions.PermissionState
import com.bossmg.android.lifelog.feature.settings.api.ThemePreference
import com.bossmg.android.lifelog.feature.settings.impl.domain.model.AppLanguage

/** The settings screen. */
@Immutable
internal data class SettingsState(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val account: AccountUi = AccountUi.Loading,
    /** The Root should show the Google account picker, once. */
    val isGoogleSignInRequestPending: Boolean = false,
    /** The account picker is up or the sign-in is running; the account buttons wait for it. */
    val isSigningIn: Boolean = false,
    /** The sign-out is running; the account buttons wait for it. */
    val isSigningOut: Boolean = false,
    val isSignOutConfirmVisible: Boolean = false,
    /** A sync is running, in the background or started from this screen. */
    val isSyncing: Boolean = false,
    val isReminderEnabled: Boolean = false,
    /** The reminder is being turned on or off; the toggle waits for it. */
    val isReminderUpdating: Boolean = false,
    val notificationPermission: PermissionState = PermissionState.NOT_DETERMINED,
    /** The Root should ask for the notification permission, once. */
    val isNotificationPermissionRequestPending: Boolean = false,
    /** The system permission dialog is up; the toggle waits for its answer. */
    val isRequestingNotificationPermission: Boolean = false,
    /** Explains why notifications are needed before asking again after a refusal. */
    val isNotificationRationaleVisible: Boolean = false,
    val userMessage: UiText? = null,
) {
    /** Signing in or out is pending or running, so neither may start. */
    val isAccountBusy: Boolean
        get() = isGoogleSignInRequestPending || isSigningIn || isSigningOut

    /** Turning the reminder on or off is possible now. */
    val isReminderToggleEnabled: Boolean
        get() =
            !isReminderUpdating &&
                !isNotificationPermissionRequestPending &&
                !isRequestingNotificationPermission &&
                // Only the system settings can allow notifications now; turning off still works.
                (isReminderEnabled || notificationPermission != PermissionState.PERMANENTLY_DENIED)
}
