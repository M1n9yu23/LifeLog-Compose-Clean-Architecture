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

import com.bossmg.android.lifelog.core.presentation.permissions.PermissionState
import com.bossmg.android.lifelog.feature.settings.api.ThemePreference
import com.bossmg.android.lifelog.feature.settings.impl.domain.model.AppLanguage

internal sealed interface SettingsAction {
    data object OnBackClick : SettingsAction

    data class OnThemeSelect(val preference: ThemePreference) : SettingsAction

    data class OnLanguageSelect(val language: AppLanguage) : SettingsAction

    data object OnSignInClick : SettingsAction

    data object OnGoogleSignInLaunched : SettingsAction

    /** How the account picker the Root showed ended. */
    data class OnGoogleSignInResult(val result: GoogleSignInResult) : SettingsAction

    data object OnSignOutClick : SettingsAction

    data object OnSignOutConfirm : SettingsAction

    data object OnSignOutDismiss : SettingsAction

    data object OnSyncNowClick : SettingsAction

    data class OnReminderToggle(val enabled: Boolean) : SettingsAction

    data object OnNotificationRationaleConfirm : SettingsAction

    data object OnNotificationRationaleDismiss : SettingsAction

    /** The Root opens the app settings. */
    data object OnOpenSettingsClick : SettingsAction

    data object OnNotificationPermissionRequestLaunched : SettingsAction

    /** The answer to a request the Root made. */
    data class OnNotificationPermissionResult(val state: PermissionState) : SettingsAction

    /** The permission as queried when the screen resumes; it never turns the reminder on by itself. */
    data class OnNotificationPermissionRechecked(val state: PermissionState) : SettingsAction

    data object OnMessageShown : SettingsAction
}
