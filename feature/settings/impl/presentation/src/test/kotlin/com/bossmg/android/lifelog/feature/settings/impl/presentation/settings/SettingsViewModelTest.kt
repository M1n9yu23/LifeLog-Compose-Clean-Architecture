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

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.core.presentation.UiText
import com.bossmg.android.lifelog.core.presentation.permissions.PermissionState
import com.bossmg.android.lifelog.core.presentation.toUiText
import com.bossmg.android.lifelog.feature.auth.api.AuthError
import com.bossmg.android.lifelog.feature.auth.api.FakeSessionCommands
import com.bossmg.android.lifelog.feature.auth.api.FakeSessionObserver
import com.bossmg.android.lifelog.feature.auth.api.GoogleIdToken
import com.bossmg.android.lifelog.feature.auth.api.Session
import com.bossmg.android.lifelog.feature.auth.api.User
import com.bossmg.android.lifelog.feature.journal.api.FakeJournalCommands
import com.bossmg.android.lifelog.feature.journal.api.FakeJournalSyncScheduler
import com.bossmg.android.lifelog.feature.reminder.api.FakeReminderSettings
import com.bossmg.android.lifelog.feature.settings.api.ThemePreference
import com.bossmg.android.lifelog.feature.settings.impl.domain.SignInWithGoogle
import com.bossmg.android.lifelog.feature.settings.impl.domain.SignOut
import com.bossmg.android.lifelog.feature.settings.impl.domain.error.SignInError
import com.bossmg.android.lifelog.feature.settings.impl.domain.error.SignOutError
import com.bossmg.android.lifelog.feature.settings.impl.domain.model.AppLanguage
import com.bossmg.android.lifelog.feature.settings.impl.domain.repository.FakeAppearanceRepository
import com.bossmg.android.lifelog.feature.settings.impl.presentation.R
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val appearance = FakeAppearanceRepository()
    private val sessionObserver = FakeSessionObserver()
    private val sessionCommands = FakeSessionCommands(sessionObserver)
    private val journalCommands = FakeJournalCommands()
    private val syncScheduler = FakeJournalSyncScheduler()
    private val reminderSettings = FakeReminderSettings()
    private val token = GoogleIdToken("id-token")

    @BeforeEach
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    /**
     * Builds the ViewModel over the fakes with a collector on its state. The use cases' application
     * scope is the test's background scope, so their work runs on [runCurrent].
     */
    private fun TestScope.viewModel(): SettingsViewModel {
        val viewModel =
            SettingsViewModel(
                appearanceRepository = appearance,
                sessionObserver = sessionObserver,
                signInWithGoogle = SignInWithGoogle(sessionCommands, journalCommands, syncScheduler, backgroundScope),
                signOut = SignOut(sessionCommands, journalCommands, syncScheduler, backgroundScope),
                journalCommands = journalCommands,
                syncScheduler = syncScheduler,
                reminderSettings = reminderSettings,
            )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        return viewModel
    }

    private fun SettingsViewModel.signInWithPicker(result: GoogleSignInResult) {
        onAction(SettingsAction.OnSignInClick)
        onAction(SettingsAction.OnGoogleSignInLaunched)
        onAction(SettingsAction.OnGoogleSignInResult(result))
    }

    // Appearance

    @Test
    fun state_storedTheme_showsIt() =
        runTest {
            appearance.themePreference.value = ThemePreference.DARK

            assertThat(viewModel().state.value.themePreference).isEqualTo(ThemePreference.DARK)
        }

    @Test
    fun onThemeSelect_writeSucceeds_showsTheNewTheme() =
        runTest {
            val viewModel = viewModel()

            viewModel.onAction(SettingsAction.OnThemeSelect(ThemePreference.LIGHT))

            assertThat(viewModel.state.value.themePreference).isEqualTo(ThemePreference.LIGHT)
            assertThat(viewModel.state.value.userMessage).isNull()
        }

    @Test
    fun onThemeSelect_writeFails_keepsThemeAndShowsError() =
        runTest {
            appearance.setThemeOutcome = Outcome.Failure(DataError.Local.UNKNOWN)
            val viewModel = viewModel()

            viewModel.onAction(SettingsAction.OnThemeSelect(ThemePreference.DARK))

            assertThat(viewModel.state.value.themePreference).isEqualTo(ThemePreference.SYSTEM)
            assertThat(viewModel.state.value.userMessage).isEqualTo(DataError.Local.UNKNOWN.toUiText())
        }

    @Test
    fun state_firstCollection_showsThePlatformLanguage() =
        runTest {
            appearance.platformLanguage = AppLanguage.ENGLISH

            assertThat(viewModel().state.value.language).isEqualTo(AppLanguage.ENGLISH)
        }

    @Test
    fun onLanguageSelect_otherLanguage_appliesAndShowsIt() =
        runTest {
            val viewModel = viewModel()

            viewModel.onAction(SettingsAction.OnLanguageSelect(AppLanguage.KOREAN))

            assertThat(appearance.appliedLanguages).containsExactly(AppLanguage.KOREAN)
            assertThat(viewModel.state.value.language).isEqualTo(AppLanguage.KOREAN)
        }

    @Test
    fun onLanguageSelect_currentLanguage_doesNotApplyAgain() =
        runTest {
            appearance.platformLanguage = AppLanguage.KOREAN
            val viewModel = viewModel()

            viewModel.onAction(SettingsAction.OnLanguageSelect(AppLanguage.KOREAN))

            assertThat(appearance.appliedLanguages).isEmpty()
        }

    @Test
    fun onLanguageSelect_sameLanguageTwice_appliesOnce() =
        runTest {
            val viewModel = viewModel()

            viewModel.onAction(SettingsAction.OnLanguageSelect(AppLanguage.ENGLISH))
            viewModel.onAction(SettingsAction.OnLanguageSelect(AppLanguage.ENGLISH))

            assertThat(appearance.appliedLanguages).containsExactly(AppLanguage.ENGLISH)
        }

    // Account

    @Test
    fun state_signedOut_showsSignedOut() =
        runTest {
            assertThat(viewModel().state.value.account).isEqualTo(AccountUi.SignedOut)
        }

    @Test
    fun state_signedInWithName_showsNameAndEmail() =
        runTest {
            sessionObserver.session.value = Session.SignedIn(User(id = "u", displayName = "MinGyu", email = "m@example.com"))

            assertThat(viewModel().state.value.account).isEqualTo(AccountUi.SignedIn(name = "MinGyu", email = "m@example.com"))
        }

    @Test
    fun state_signedInWithoutName_showsTheEmailOnce() =
        runTest {
            sessionObserver.session.value = Session.SignedIn(User(id = "u", displayName = null, email = "m@example.com"))

            assertThat(viewModel().state.value.account).isEqualTo(AccountUi.SignedIn(name = "m@example.com", email = null))
        }

    @Test
    fun onSignInClick_idle_asksTheRootForThePicker() =
        runTest {
            val viewModel = viewModel()

            viewModel.onAction(SettingsAction.OnSignInClick)

            assertThat(viewModel.state.value.isGoogleSignInRequestPending).isTrue()
            assertThat(viewModel.state.value.isAccountBusy).isTrue()
        }

    @Test
    fun onGoogleSignInLaunched_clearsThePendingRequestAndShowsSigningIn() =
        runTest {
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnSignInClick)

            viewModel.onAction(SettingsAction.OnGoogleSignInLaunched)

            assertThat(viewModel.state.value.isGoogleSignInRequestPending).isFalse()
            assertThat(viewModel.state.value.isSigningIn).isTrue()
        }

    @Test
    fun onSignInClick_pickerAlreadyUp_doesNotAskAgain() =
        runTest {
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnSignInClick)
            viewModel.onAction(SettingsAction.OnGoogleSignInLaunched)

            viewModel.onAction(SettingsAction.OnSignInClick)

            assertThat(viewModel.state.value.isGoogleSignInRequestPending).isFalse()
        }

    @Test
    fun onGoogleSignInResult_signInRunning_staysSigningIn() =
        runTest {
            sessionCommands.signInGate = CompletableDeferred()
            val viewModel = viewModel()

            viewModel.signInWithPicker(GoogleSignInResult.Success(token))
            runCurrent()

            assertThat(viewModel.state.value.isSigningIn).isTrue()
            assertThat(viewModel.state.value.userMessage).isNull()
        }

    @Test
    fun onGoogleSignInResult_success_signsInWithTheTokenAndShowsSignedIn() =
        runTest {
            val viewModel = viewModel()

            viewModel.signInWithPicker(GoogleSignInResult.Success(token))
            runCurrent()

            val state = viewModel.state.value
            assertThat(sessionCommands.signInTokens).containsExactly(token)
            assertThat(state.isSigningIn).isFalse()
            assertThat(state.account).isEqualTo(AccountUi.SignedIn(name = "Test User", email = "test@example.com"))
            assertThat(state.userMessage).isEqualTo(UiText.StringResource(R.string.settings_message_signed_in))
            assertThat(syncScheduler.isScheduled).isTrue()
        }

    @Test
    fun onGoogleSignInResult_signInRejected_showsTheErrorStillSignedOut() =
        runTest {
            sessionCommands.signInOutcome = Outcome.Failure(AuthError.INVALID_CREDENTIAL)
            val viewModel = viewModel()

            viewModel.signInWithPicker(GoogleSignInResult.Success(token))
            runCurrent()

            val state = viewModel.state.value
            assertThat(state.isSigningIn).isFalse()
            assertThat(state.account).isEqualTo(AccountUi.SignedOut)
            assertThat(state.userMessage).isEqualTo(SignInError.INVALID_CREDENTIAL.toUiText())
        }

    @Test
    fun onGoogleSignInResult_restoreFails_showsSignedInWithTheRestoreMessage() =
        runTest {
            journalCommands.syncNowOutcome = Outcome.Failure(DataError.Network.NO_INTERNET)
            val viewModel = viewModel()

            viewModel.signInWithPicker(GoogleSignInResult.Success(token))
            runCurrent()

            val state = viewModel.state.value
            assertThat(state.account).isEqualTo(AccountUi.SignedIn(name = "Test User", email = "test@example.com"))
            assertThat(state.userMessage).isEqualTo(UiText.StringResource(R.string.settings_error_restore_failed))
        }

    @Test
    fun onGoogleSignInResult_cancelled_endsSigningInWithoutAMessage() =
        runTest {
            val viewModel = viewModel()

            viewModel.signInWithPicker(GoogleSignInResult.Cancelled)

            assertThat(viewModel.state.value.isSigningIn).isFalse()
            assertThat(viewModel.state.value.userMessage).isNull()
            assertThat(sessionCommands.signInTokens).isEmpty()
        }

    @Test
    fun onGoogleSignInResult_noCredential_showsTheNoAccountMessage() =
        runTest {
            val viewModel = viewModel()

            viewModel.signInWithPicker(GoogleSignInResult.NoCredential)

            assertThat(viewModel.state.value.isSigningIn).isFalse()
            assertThat(viewModel.state.value.userMessage).isEqualTo(UiText.StringResource(R.string.settings_error_no_google_account))
        }

    @Test
    fun onGoogleSignInResult_failure_showsTheSignInFailedMessage() =
        runTest {
            val viewModel = viewModel()

            viewModel.signInWithPicker(GoogleSignInResult.Failure)

            assertThat(viewModel.state.value.isSigningIn).isFalse()
            assertThat(viewModel.state.value.userMessage).isEqualTo(UiText.StringResource(R.string.settings_error_sign_in_failed))
        }

    @Test
    fun onSignOutClick_idle_showsTheConfirmation() =
        runTest {
            sessionObserver.session.value = Session.SignedIn(FakeSessionCommands.TEST_USER)
            val viewModel = viewModel()

            viewModel.onAction(SettingsAction.OnSignOutClick)

            assertThat(viewModel.state.value.isSignOutConfirmVisible).isTrue()
            assertThat(sessionCommands.signOutCount).isEqualTo(0)
        }

    @Test
    fun onSignOutDismiss_confirmationShown_hidesItAndStaysSignedIn() =
        runTest {
            sessionObserver.session.value = Session.SignedIn(FakeSessionCommands.TEST_USER)
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnSignOutClick)

            viewModel.onAction(SettingsAction.OnSignOutDismiss)

            assertThat(viewModel.state.value.isSignOutConfirmVisible).isFalse()
            assertThat(journalCommands.pushCount).isEqualTo(0)
        }

    @Test
    fun onSignOutConfirm_uploading_showsSigningOutAndIgnoresAnotherSignOut() =
        runTest {
            sessionObserver.session.value = Session.SignedIn(FakeSessionCommands.TEST_USER)
            journalCommands.pushGate = CompletableDeferred()
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnSignOutClick)
            viewModel.onAction(SettingsAction.OnSignOutConfirm)
            runCurrent()

            viewModel.onAction(SettingsAction.OnSignOutClick)
            viewModel.onAction(SettingsAction.OnSignOutConfirm)
            runCurrent()

            assertThat(viewModel.state.value.isSigningOut).isTrue()
            assertThat(viewModel.state.value.isSignOutConfirmVisible).isFalse()
            assertThat(journalCommands.pushCount).isEqualTo(1)
        }

    @Test
    fun onSignOutConfirm_success_signsOutAndShowsSignedOut() =
        runTest {
            sessionObserver.session.value = Session.SignedIn(FakeSessionCommands.TEST_USER)
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnSignOutClick)

            viewModel.onAction(SettingsAction.OnSignOutConfirm)
            runCurrent()

            val state = viewModel.state.value
            assertThat(state.isSignOutConfirmVisible).isFalse()
            assertThat(state.isSigningOut).isFalse()
            assertThat(state.account).isEqualTo(AccountUi.SignedOut)
            assertThat(state.userMessage).isEqualTo(UiText.StringResource(R.string.settings_message_signed_out))
            assertThat(journalCommands.clearCount).isEqualTo(1)
        }

    @Test
    fun onSignOutConfirm_uploadFails_staysSignedInAndShowsWhy() =
        runTest {
            sessionObserver.session.value = Session.SignedIn(FakeSessionCommands.TEST_USER)
            journalCommands.pushOutcome = Outcome.Failure(DataError.Network.NO_INTERNET)
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnSignOutClick)

            viewModel.onAction(SettingsAction.OnSignOutConfirm)
            runCurrent()

            val state = viewModel.state.value
            assertThat(state.isSigningOut).isFalse()
            assertThat(state.account).isEqualTo(AccountUi.SignedIn(name = "Test User", email = "test@example.com"))
            assertThat(state.userMessage).isEqualTo(SignOutError.UPLOAD_FAILED.toUiText())
        }

    @Test
    fun onSignOutConfirm_clearFails_showsSignedOutWithTheClearMessage() =
        runTest {
            sessionObserver.session.value = Session.SignedIn(FakeSessionCommands.TEST_USER)
            journalCommands.clearOutcome = Outcome.Failure(DataError.Local.UNKNOWN)
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnSignOutClick)

            viewModel.onAction(SettingsAction.OnSignOutConfirm)
            runCurrent()

            assertThat(viewModel.state.value.account).isEqualTo(AccountUi.SignedOut)
            assertThat(viewModel.state.value.userMessage).isEqualTo(SignOutError.CLEAR_FAILED.toUiText())
        }

    // Sync

    @Test
    fun state_backgroundSyncRunning_showsSyncing() =
        runTest {
            val viewModel = viewModel()

            syncScheduler.isSyncing.value = true

            assertThat(viewModel.state.value.isSyncing).isTrue()
        }

    @Test
    fun onSyncNowClick_running_showsSyncingAndSyncsOnce() =
        runTest {
            journalCommands.syncNowGate = CompletableDeferred()
            val viewModel = viewModel()

            viewModel.onAction(SettingsAction.OnSyncNowClick)
            viewModel.onAction(SettingsAction.OnSyncNowClick)

            assertThat(viewModel.state.value.isSyncing).isTrue()
            assertThat(journalCommands.syncNowCount).isEqualTo(1)
        }

    @Test
    fun onSyncNowClick_success_showsSyncedAndStopsSyncing() =
        runTest {
            val viewModel = viewModel()

            viewModel.onAction(SettingsAction.OnSyncNowClick)

            assertThat(viewModel.state.value.isSyncing).isFalse()
            assertThat(viewModel.state.value.userMessage).isEqualTo(UiText.StringResource(R.string.settings_message_synced))
        }

    @Test
    fun onSyncNowClick_failure_showsTheError() =
        runTest {
            journalCommands.syncNowOutcome = Outcome.Failure(DataError.Network.NO_INTERNET)
            val viewModel = viewModel()

            viewModel.onAction(SettingsAction.OnSyncNowClick)

            assertThat(viewModel.state.value.isSyncing).isFalse()
            assertThat(viewModel.state.value.userMessage).isEqualTo(DataError.Network.NO_INTERNET.toUiText())
        }

    @Test
    fun onMessageShown_messageShowing_clearsIt() =
        runTest {
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnSyncNowClick)

            viewModel.onAction(SettingsAction.OnMessageShown)

            assertThat(viewModel.state.value.userMessage).isNull()
        }

    // Daily reminder

    @Test
    fun state_reminderOn_showsItOn() =
        runTest {
            reminderSettings.isEnabled.value = true

            assertThat(viewModel().state.value.isReminderEnabled).isTrue()
        }

    @Test
    fun onReminderToggleOff_reminderOn_turnsItOff() =
        runTest {
            reminderSettings.isEnabled.value = true
            val viewModel = viewModel()

            viewModel.onAction(SettingsAction.OnReminderToggle(enabled = false))

            assertThat(reminderSettings.disableCount).isEqualTo(1)
            assertThat(viewModel.state.value.isReminderEnabled).isFalse()
        }

    @Test
    fun onReminderToggle_updating_disablesTheToggleUntilDone() =
        runTest {
            reminderSettings.isEnabled.value = true
            reminderSettings.gate = CompletableDeferred()
            val viewModel = viewModel()

            viewModel.onAction(SettingsAction.OnReminderToggle(enabled = false))
            viewModel.onAction(SettingsAction.OnReminderToggle(enabled = false))

            assertThat(viewModel.state.value.isReminderUpdating).isTrue()
            assertThat(viewModel.state.value.isReminderToggleEnabled).isFalse()
            assertThat(reminderSettings.disableCount).isEqualTo(1)

            reminderSettings.gate?.complete(Unit)
            assertThat(viewModel.state.value.isReminderUpdating).isFalse()
        }

    @Test
    fun onReminderToggleOn_permissionGranted_turnsItOnWithoutAsking() =
        runTest {
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnNotificationPermissionRechecked(PermissionState.GRANTED))

            viewModel.onAction(SettingsAction.OnReminderToggle(enabled = true))

            assertThat(reminderSettings.enableCount).isEqualTo(1)
            assertThat(viewModel.state.value.isReminderEnabled).isTrue()
            assertThat(viewModel.state.value.isNotificationPermissionRequestPending).isFalse()
        }

    @Test
    fun onReminderToggleOn_neverAsked_asksTheRootForThePermission() =
        runTest {
            val viewModel = viewModel()

            viewModel.onAction(SettingsAction.OnReminderToggle(enabled = true))

            assertThat(viewModel.state.value.isNotificationPermissionRequestPending).isTrue()
            assertThat(viewModel.state.value.isReminderToggleEnabled).isFalse()
            assertThat(reminderSettings.enableCount).isEqualTo(0)
        }

    @Test
    fun onReminderToggleOn_requestAlreadyPending_doesNotAskTwice() =
        runTest {
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnReminderToggle(enabled = true))
            viewModel.onAction(SettingsAction.OnNotificationPermissionRequestLaunched)

            viewModel.onAction(SettingsAction.OnReminderToggle(enabled = true))

            assertThat(viewModel.state.value.isNotificationPermissionRequestPending).isFalse()
            assertThat(viewModel.state.value.isRequestingNotificationPermission).isTrue()
        }

    @Test
    fun onNotificationPermissionRequestLaunched_pending_marksTheRequestInFlight() =
        runTest {
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnReminderToggle(enabled = true))

            viewModel.onAction(SettingsAction.OnNotificationPermissionRequestLaunched)

            assertThat(viewModel.state.value.isNotificationPermissionRequestPending).isFalse()
            assertThat(viewModel.state.value.isRequestingNotificationPermission).isTrue()
        }

    @Test
    fun onNotificationPermissionResult_granted_turnsTheReminderOn() =
        runTest {
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnReminderToggle(enabled = true))
            viewModel.onAction(SettingsAction.OnNotificationPermissionRequestLaunched)

            viewModel.onAction(SettingsAction.OnNotificationPermissionResult(PermissionState.GRANTED))

            val state = viewModel.state.value
            assertThat(state.notificationPermission).isEqualTo(PermissionState.GRANTED)
            assertThat(state.isRequestingNotificationPermission).isFalse()
            assertThat(state.isReminderEnabled).isTrue()
            assertThat(reminderSettings.enableCount).isEqualTo(1)
        }

    @Test
    fun onNotificationPermissionResult_denied_keepsTheReminderOff() =
        runTest {
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnReminderToggle(enabled = true))
            viewModel.onAction(SettingsAction.OnNotificationPermissionRequestLaunched)

            viewModel.onAction(SettingsAction.OnNotificationPermissionResult(PermissionState.DENIED))

            val state = viewModel.state.value
            assertThat(state.notificationPermission).isEqualTo(PermissionState.DENIED)
            assertThat(state.isRequestingNotificationPermission).isFalse()
            assertThat(state.isReminderEnabled).isFalse()
            assertThat(reminderSettings.enableCount).isEqualTo(0)
        }

    @Test
    fun onNotificationPermissionResult_permanentlyDenied_keepsTheReminderOffAndBlocksTheToggle() =
        runTest {
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnReminderToggle(enabled = true))
            viewModel.onAction(SettingsAction.OnNotificationPermissionRequestLaunched)

            viewModel.onAction(SettingsAction.OnNotificationPermissionResult(PermissionState.PERMANENTLY_DENIED))

            assertThat(viewModel.state.value.isReminderEnabled).isFalse()
            assertThat(viewModel.state.value.isReminderToggleEnabled).isFalse()
        }

    @Test
    fun onReminderToggleOn_deniedBefore_showsTheRationaleFirst() =
        runTest {
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnNotificationPermissionRechecked(PermissionState.DENIED))

            viewModel.onAction(SettingsAction.OnReminderToggle(enabled = true))

            assertThat(viewModel.state.value.isNotificationRationaleVisible).isTrue()
            assertThat(viewModel.state.value.isNotificationPermissionRequestPending).isFalse()
        }

    @Test
    fun onNotificationRationaleConfirm_rationaleShown_asksAgain() =
        runTest {
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnNotificationPermissionRechecked(PermissionState.DENIED))
            viewModel.onAction(SettingsAction.OnReminderToggle(enabled = true))

            viewModel.onAction(SettingsAction.OnNotificationRationaleConfirm)

            assertThat(viewModel.state.value.isNotificationRationaleVisible).isFalse()
            assertThat(viewModel.state.value.isNotificationPermissionRequestPending).isTrue()
        }

    @Test
    fun onNotificationRationaleDismiss_rationaleShown_hidesItWithoutAsking() =
        runTest {
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnNotificationPermissionRechecked(PermissionState.DENIED))
            viewModel.onAction(SettingsAction.OnReminderToggle(enabled = true))

            viewModel.onAction(SettingsAction.OnNotificationRationaleDismiss)

            assertThat(viewModel.state.value.isNotificationRationaleVisible).isFalse()
            assertThat(viewModel.state.value.isNotificationPermissionRequestPending).isFalse()
            assertThat(viewModel.state.value.isReminderEnabled).isFalse()
        }

    @Test
    fun onReminderToggleOn_permanentlyDenied_neitherAsksNorTurnsOn() =
        runTest {
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnNotificationPermissionRechecked(PermissionState.PERMANENTLY_DENIED))

            viewModel.onAction(SettingsAction.OnReminderToggle(enabled = true))

            val state = viewModel.state.value
            assertThat(state.isNotificationPermissionRequestPending).isFalse()
            assertThat(state.isNotificationRationaleVisible).isFalse()
            assertThat(reminderSettings.enableCount).isEqualTo(0)
        }

    @Test
    fun state_reminderOnButPermanentlyDenied_stillLetsTheUserTurnItOff() =
        runTest {
            reminderSettings.isEnabled.value = true
            val viewModel = viewModel()

            viewModel.onAction(SettingsAction.OnNotificationPermissionRechecked(PermissionState.PERMANENTLY_DENIED))

            assertThat(viewModel.state.value.isReminderToggleEnabled).isTrue()
        }

    @Test
    fun onNotificationPermissionRechecked_afterPermanentDenial_keepsPermanentlyDenied() =
        runTest {
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnNotificationPermissionResult(PermissionState.PERMANENTLY_DENIED))

            // The resume right after the request cannot tell "never asked" from "permanently denied".
            viewModel.onAction(SettingsAction.OnNotificationPermissionRechecked(PermissionState.NOT_DETERMINED))

            assertThat(viewModel.state.value.notificationPermission).isEqualTo(PermissionState.PERMANENTLY_DENIED)
        }

    @Test
    fun onNotificationPermissionRechecked_requestInFlight_clearsTheInFlightFlag() =
        runTest {
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnReminderToggle(enabled = true))
            viewModel.onAction(SettingsAction.OnNotificationPermissionRequestLaunched)

            viewModel.onAction(SettingsAction.OnNotificationPermissionRechecked(PermissionState.DENIED))

            assertThat(viewModel.state.value.isRequestingNotificationPermission).isFalse()
        }

    @Test
    fun onNotificationPermissionRechecked_grantedInTheSystemSettings_doesNotTurnTheReminderOn() =
        runTest {
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnNotificationPermissionRechecked(PermissionState.PERMANENTLY_DENIED))

            viewModel.onAction(SettingsAction.OnNotificationPermissionRechecked(PermissionState.GRANTED))

            assertThat(viewModel.state.value.notificationPermission).isEqualTo(PermissionState.GRANTED)
            assertThat(viewModel.state.value.isReminderToggleEnabled).isTrue()
            assertThat(reminderSettings.enableCount).isEqualTo(0)
        }
}
