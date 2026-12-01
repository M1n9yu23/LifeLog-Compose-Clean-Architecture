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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bossmg.android.lifelog.core.domain.fold
import com.bossmg.android.lifelog.core.domain.onFailure
import com.bossmg.android.lifelog.core.presentation.UiText
import com.bossmg.android.lifelog.core.presentation.permissions.PermissionState
import com.bossmg.android.lifelog.core.presentation.permissions.mergeRechecked
import com.bossmg.android.lifelog.core.presentation.toUiText
import com.bossmg.android.lifelog.feature.auth.api.GoogleIdToken
import com.bossmg.android.lifelog.feature.auth.api.SessionObserver
import com.bossmg.android.lifelog.feature.journal.api.JournalCommands
import com.bossmg.android.lifelog.feature.journal.api.JournalSyncScheduler
import com.bossmg.android.lifelog.feature.reminder.api.ReminderSettings
import com.bossmg.android.lifelog.feature.settings.api.ThemePreference
import com.bossmg.android.lifelog.feature.settings.impl.domain.SignInWithGoogle
import com.bossmg.android.lifelog.feature.settings.impl.domain.SignOut
import com.bossmg.android.lifelog.feature.settings.impl.domain.model.AppLanguage
import com.bossmg.android.lifelog.feature.settings.impl.domain.repository.AppearanceRepository
import com.bossmg.android.lifelog.feature.settings.impl.presentation.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Appearance, the account and its sync, and the daily reminder.
 *
 * Signing in and out run in the application scope (see [SignInWithGoogle] and [SignOut]): leaving
 * the screen does not stop them, it only drops the message about how they ended.
 */
@HiltViewModel
internal class SettingsViewModel @Inject constructor(
    private val appearanceRepository: AppearanceRepository,
    sessionObserver: SessionObserver,
    private val signInWithGoogle: SignInWithGoogle,
    private val signOut: SignOut,
    private val journalCommands: JournalCommands,
    syncScheduler: JournalSyncScheduler,
    private val reminderSettings: ReminderSettings,
) : ViewModel() {
    /** The fields this ViewModel writes; the others come from the streams combined below. */
    private val local = MutableStateFlow(SettingsState())

    /** A sync started from this screen is running. */
    private val isSyncingHere = MutableStateFlow(false)

    val state: StateFlow<SettingsState> =
        combine(
            local,
            appearanceRepository.themePreference.catch { emit(ThemePreference.SYSTEM) },
            sessionObserver.session.map { it.toAccountUi() }.catch { emit(AccountUi.SignedOut) },
            combine(syncScheduler.isSyncing.catch { emit(false) }, isSyncingHere) { inBackground, here -> inBackground || here },
            reminderSettings.isEnabled.catch { emit(false) },
        ) { written, themePreference, account, isSyncing, isReminderEnabled ->
            written.copy(
                themePreference = themePreference,
                account = account,
                isSyncing = isSyncing,
                isReminderEnabled = isReminderEnabled,
            )
        }
            // The user can change the app language in the system settings while away, so it is
            // read again whenever the screen comes back.
            .onStart { local.update { it.copy(language = appearanceRepository.currentLanguage()) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), SettingsState())

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.OnThemeSelect -> {
                setThemePreference(action.preference)
            }

            is SettingsAction.OnLanguageSelect -> {
                setLanguage(action.language)
            }

            SettingsAction.OnSignInClick -> {
                if (!local.value.isAccountBusy) local.update { it.copy(isGoogleSignInRequestPending = true) }
            }

            SettingsAction.OnGoogleSignInLaunched -> {
                local.update { it.copy(isGoogleSignInRequestPending = false, isSigningIn = true) }
            }

            is SettingsAction.OnGoogleSignInResult -> {
                onGoogleSignInResult(action.result)
            }

            SettingsAction.OnSignOutClick -> {
                if (!local.value.isAccountBusy) local.update { it.copy(isSignOutConfirmVisible = true) }
            }

            SettingsAction.OnSignOutConfirm -> {
                local.update { it.copy(isSignOutConfirmVisible = false) }
                startSignOut()
            }

            SettingsAction.OnSignOutDismiss -> {
                local.update { it.copy(isSignOutConfirmVisible = false) }
            }

            SettingsAction.OnSyncNowClick -> {
                syncNow()
            }

            is SettingsAction.OnReminderToggle -> {
                onReminderToggle(action.enabled)
            }

            SettingsAction.OnNotificationRationaleConfirm -> {
                local.update { it.copy(isNotificationRationaleVisible = false) }
                requestNotificationPermission()
            }

            SettingsAction.OnNotificationRationaleDismiss -> {
                local.update { it.copy(isNotificationRationaleVisible = false) }
            }

            SettingsAction.OnNotificationPermissionRequestLaunched -> {
                local.update {
                    it.copy(isNotificationPermissionRequestPending = false, isRequestingNotificationPermission = true)
                }
            }

            is SettingsAction.OnNotificationPermissionResult -> {
                local.update { it.copy(notificationPermission = action.state, isRequestingNotificationPermission = false) }
                // Only the reminder toggle asks, so a grant finishes turning the reminder on.
                if (action.state == PermissionState.GRANTED) updateReminder(enabled = true)
            }

            is SettingsAction.OnNotificationPermissionRechecked -> {
                local.update {
                    it.copy(
                        notificationPermission = it.notificationPermission.mergeRechecked(action.state),
                        isRequestingNotificationPermission = false,
                    )
                }
            }

            SettingsAction.OnMessageShown -> {
                local.update { it.copy(userMessage = null) }
            }

            SettingsAction.OnBackClick,
            SettingsAction.OnOpenSettingsClick,
            -> {
                // Handled by the Root.
            }
        }
    }

    private fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch {
            appearanceRepository
                .setThemePreference(preference)
                .onFailure { error -> showMessage(error.toUiText()) }
        }
    }

    private fun setLanguage(language: AppLanguage) {
        // Applying the same language again would reconfigure every screen for nothing.
        if (language == local.value.language) return
        local.update { it.copy(language = language) }
        appearanceRepository.setLanguage(language)
    }

    private fun onGoogleSignInResult(result: GoogleSignInResult) {
        when (result) {
            is GoogleSignInResult.Success -> {
                startSignIn(result.idToken)
            }

            GoogleSignInResult.Cancelled -> {
                local.update { it.copy(isSigningIn = false) }
            }

            GoogleSignInResult.NoCredential -> {
                local.update {
                    it.copy(isSigningIn = false, userMessage = UiText.StringResource(R.string.settings_error_no_google_account))
                }
            }

            GoogleSignInResult.Failure -> {
                local.update {
                    it.copy(isSigningIn = false, userMessage = UiText.StringResource(R.string.settings_error_sign_in_failed))
                }
            }
        }
    }

    private fun startSignIn(idToken: GoogleIdToken) {
        local.update { it.copy(isSigningIn = true) }
        viewModelScope.launch {
            val message =
                signInWithGoogle(idToken).fold(
                    onSuccess = { UiText.StringResource(R.string.settings_message_signed_in) },
                    onFailure = { error ->
                        Timber.w("Signing in did not complete: %s", error)
                        error.toUiText()
                    },
                )
            local.update { it.copy(isSigningIn = false, userMessage = message) }
        }
    }

    private fun startSignOut() {
        if (local.value.isAccountBusy) return
        local.update { it.copy(isSigningOut = true) }
        viewModelScope.launch {
            val message =
                signOut().fold(
                    onSuccess = { UiText.StringResource(R.string.settings_message_signed_out) },
                    onFailure = { error ->
                        Timber.w("Signing out did not complete: %s", error)
                        error.toUiText()
                    },
                )
            local.update { it.copy(isSigningOut = false, userMessage = message) }
        }
    }

    private fun syncNow() {
        if (isSyncingHere.value) return
        isSyncingHere.value = true
        viewModelScope.launch {
            val message =
                journalCommands.syncNow().fold(
                    onSuccess = { UiText.StringResource(R.string.settings_message_synced) },
                    onFailure = { error -> error.toUiText() },
                )
            isSyncingHere.value = false
            showMessage(message)
        }
    }

    private fun onReminderToggle(enabled: Boolean) {
        if (!enabled) {
            updateReminder(enabled = false)
            return
        }
        when (local.value.notificationPermission) {
            PermissionState.GRANTED -> updateReminder(enabled = true)

            PermissionState.NOT_DETERMINED -> requestNotificationPermission()

            PermissionState.DENIED -> local.update { it.copy(isNotificationRationaleVisible = true) }

            // The screen offers the system settings instead; asking again would show nothing.
            PermissionState.PERMANENTLY_DENIED -> Unit
        }
    }

    private fun requestNotificationPermission() {
        val current = local.value
        if (current.isNotificationPermissionRequestPending || current.isRequestingNotificationPermission) return
        local.update { it.copy(isNotificationPermissionRequestPending = true) }
    }

    private fun updateReminder(enabled: Boolean) {
        if (local.value.isReminderUpdating) return
        local.update { it.copy(isReminderUpdating = true) }
        viewModelScope.launch {
            if (enabled) reminderSettings.enable() else reminderSettings.disable()
            local.update { it.copy(isReminderUpdating = false) }
        }
    }

    private fun showMessage(message: UiText) {
        local.update { it.copy(userMessage = message) }
    }
}
