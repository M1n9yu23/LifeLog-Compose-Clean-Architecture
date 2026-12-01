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

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bossmg.android.lifelog.core.designsystem.component.ConfirmDialog
import com.bossmg.android.lifelog.core.designsystem.component.LifeLogScaffold
import com.bossmg.android.lifelog.core.designsystem.icon.LifeLogIcons
import com.bossmg.android.lifelog.core.designsystem.theme.LifeLogTheme
import com.bossmg.android.lifelog.core.presentation.permissions.Permission
import com.bossmg.android.lifelog.core.presentation.permissions.PermissionState
import com.bossmg.android.lifelog.core.presentation.permissions.rememberPermissionRequester
import com.bossmg.android.lifelog.feature.settings.api.ThemePreference
import com.bossmg.android.lifelog.feature.settings.impl.domain.model.AppLanguage
import com.bossmg.android.lifelog.feature.settings.impl.presentation.R

/** The size of the small picture of the app beside each theme option. */
private val ThemeSwatchWidth = 48.dp
private val ThemeSwatchHeight = 28.dp
private val ThemeSwatchBorderWidth = 1.dp

/** The accent-colored bar inside the theme picture, standing in for a button. */
private val ThemeSwatchAccentWidth = 12.dp
private val ThemeSwatchAccentHeight = 6.dp

/** The progress indicator inside a button, sized to the button's text. */
private val ButtonProgressSize = 16.dp
private val ButtonProgressStrokeWidth = 2.dp

/**
 * The settings.
 *
 * @param googleServerClientId the OAuth web client id Google ID tokens are issued for; empty when
 *   the build has none, in which case signing in reports a failure.
 */
@Composable
internal fun SettingsRoot(
    googleServerClientId: String,
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val notificationPermission =
        rememberPermissionRequester(Permission.NOTIFICATIONS) { result ->
            viewModel.onAction(SettingsAction.OnNotificationPermissionResult(result))
        }
    val googleSignIn =
        rememberGoogleSignInRequester(googleServerClientId) { result ->
            viewModel.onAction(SettingsAction.OnGoogleSignInResult(result))
        }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onAction(SettingsAction.OnNotificationPermissionRechecked(notificationPermission.currentState()))
    }

    LaunchedEffect(state.isNotificationPermissionRequestPending) {
        if (state.isNotificationPermissionRequestPending) {
            // First, so a grant answered synchronously lands after the in-flight flag.
            viewModel.onAction(SettingsAction.OnNotificationPermissionRequestLaunched)
            notificationPermission.launch()
        }
    }

    LaunchedEffect(state.isGoogleSignInRequestPending) {
        if (state.isGoogleSignInRequestPending) {
            viewModel.onAction(SettingsAction.OnGoogleSignInLaunched)
            googleSignIn.launch()
        }
    }

    state.userMessage?.let { message ->
        LaunchedEffect(message) {
            snackbarHostState.showSnackbar(message.resolve(context))
            viewModel.onAction(SettingsAction.OnMessageShown)
        }
    }

    SettingsScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onAction = { action ->
            when (action) {
                SettingsAction.OnBackClick -> {
                    onBack()
                }

                SettingsAction.OnOpenSettingsClick -> {
                    viewModel.onAction(action)
                    notificationPermission.openAppSettings()
                }

                else -> {
                    viewModel.onAction(action)
                }
            }
        },
    )
}

@Composable
internal fun SettingsScreen(
    state: SettingsState,
    onAction: (SettingsAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    LifeLogScaffold(
        modifier = modifier,
        topBar = { SettingsTopBar(onBackClick = { onAction(SettingsAction.OnBackClick) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = LifeLogTheme.spacing.screenMargin),
            verticalArrangement = Arrangement.spacedBy(LifeLogTheme.spacing.section),
        ) {
            ThemeSection(selected = state.themePreference, onSelect = { onAction(SettingsAction.OnThemeSelect(it)) })
            LanguageSection(selected = state.language, onSelect = { onAction(SettingsAction.OnLanguageSelect(it)) })
            AccountSection(state = state, onAction = onAction)
            ReminderSection(state = state, onAction = onAction)
            Spacer(modifier = Modifier.height(LifeLogTheme.spacing.section))
        }
    }

    if (state.isSignOutConfirmVisible) {
        ConfirmDialog(
            title = stringResource(R.string.settings_sign_out_confirm_title),
            message = stringResource(R.string.settings_sign_out_confirm_message),
            confirmText = stringResource(R.string.settings_sign_out),
            dismissText = stringResource(R.string.settings_cancel),
            onConfirm = { onAction(SettingsAction.OnSignOutConfirm) },
            onDismiss = { onAction(SettingsAction.OnSignOutDismiss) },
        )
    }

    if (state.isNotificationRationaleVisible) {
        ConfirmDialog(
            title = stringResource(R.string.settings_notification_rationale_title),
            message = stringResource(R.string.settings_notification_rationale_message),
            confirmText = stringResource(R.string.settings_notification_rationale_confirm),
            dismissText = stringResource(R.string.settings_cancel),
            onConfirm = { onAction(SettingsAction.OnNotificationRationaleConfirm) },
            onDismiss = { onAction(SettingsAction.OnNotificationRationaleDismiss) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsTopBar(onBackClick: () -> Unit) {
    TopAppBar(
        title = { Text(text = stringResource(R.string.settings_title), style = MaterialTheme.typography.titleMedium) },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(imageVector = LifeLogIcons.ChevronLeft, contentDescription = stringResource(R.string.settings_cd_back))
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )
}

@Composable
private fun SettingsSection(
    @StringRes titleRes: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = LifeLogTheme.spacing.small),
        )
        content()
    }
}

@Composable
private fun ThemeSection(
    selected: ThemePreference,
    onSelect: (ThemePreference) -> Unit,
) {
    SettingsSection(titleRes = R.string.settings_theme_section) {
        Column(modifier = Modifier.selectableGroup()) {
            ThemePreference.entries.forEach { preference ->
                OptionRow(
                    label = stringResource(preference.labelRes),
                    selected = preference == selected,
                    onClick = { onSelect(preference) },
                    trailing = { ThemeSwatch(preference = preference) },
                )
            }
        }
    }
}

@Composable
private fun LanguageSection(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
) {
    SettingsSection(titleRes = R.string.settings_language_section) {
        Column(modifier = Modifier.selectableGroup()) {
            AppLanguage.entries.forEach { language ->
                OptionRow(
                    label = stringResource(language.labelRes),
                    selected = language == selected,
                    onClick = { onSelect(language) },
                )
            }
        }
    }
}

/** One choice of a single-choice group; the whole row is the touch target. */
@Composable
private fun OptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
                .padding(vertical = LifeLogTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The row handles the click, so the button only shows the selection.
        RadioButton(selected = selected, onClick = null)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier =
                Modifier
                    .weight(1f)
                    .padding(start = LifeLogTheme.spacing.medium),
        )
        trailing()
    }
}

/** A small picture of the app in the theme, drawn with the theme's own colors. */
@Composable
private fun ThemeSwatch(preference: ThemePreference) {
    val shape = LifeLogTheme.shapes.extraSmall
    val outline = MaterialTheme.colorScheme.outline
    Row(
        modifier =
            Modifier
                .size(width = ThemeSwatchWidth, height = ThemeSwatchHeight)
                .clip(shape)
                .border(width = ThemeSwatchBorderWidth, color = outline, shape = shape),
    ) {
        when (preference) {
            ThemePreference.SYSTEM -> {
                ThemeSwatchHalf(darkTheme = false, modifier = Modifier.weight(1f))
                ThemeSwatchHalf(darkTheme = true, modifier = Modifier.weight(1f))
            }

            ThemePreference.LIGHT -> {
                ThemeSwatchHalf(darkTheme = false, modifier = Modifier.weight(1f))
            }

            ThemePreference.DARK -> {
                ThemeSwatchHalf(darkTheme = true, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ThemeSwatchHalf(
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    LifeLogTheme(darkTheme = darkTheme) {
        Box(
            modifier =
                modifier
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(LifeLogTheme.spacing.extraSmall),
        ) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(width = ThemeSwatchAccentWidth, height = ThemeSwatchAccentHeight)
                        .clip(LifeLogTheme.shapes.extraSmall)
                        .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

@Composable
private fun AccountSection(
    state: SettingsState,
    onAction: (SettingsAction) -> Unit,
) {
    SettingsSection(titleRes = R.string.settings_account_section) {
        when (val account = state.account) {
            AccountUi.Loading -> {
                CircularProgressIndicator(modifier = Modifier.size(ButtonProgressSize))
            }

            AccountUi.SignedOut -> {
                Text(
                    text = stringResource(R.string.settings_account_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(LifeLogTheme.spacing.medium))
                Button(onClick = { onAction(SettingsAction.OnSignInClick) }, enabled = !state.isAccountBusy) {
                    if (state.isSigningIn) {
                        ButtonProgress()
                    } else {
                        Text(text = stringResource(R.string.settings_sign_in_with_google))
                    }
                }
            }

            is AccountUi.SignedIn -> {
                SignedInAccount(account = account, state = state, onAction = onAction)
            }
        }
    }
}

@Composable
private fun SignedInAccount(
    account: AccountUi.SignedIn,
    state: SettingsState,
    onAction: (SettingsAction) -> Unit,
) {
    Text(text = account.name, style = MaterialTheme.typography.bodyLarge)
    account.email?.let { email ->
        Text(text = email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Spacer(modifier = Modifier.height(LifeLogTheme.spacing.medium))
    Row(horizontalArrangement = Arrangement.spacedBy(LifeLogTheme.spacing.small)) {
        OutlinedButton(
            onClick = { onAction(SettingsAction.OnSyncNowClick) },
            enabled = !state.isSyncing && !state.isAccountBusy,
        ) {
            if (state.isSyncing) {
                ButtonProgress()
                Text(
                    text = stringResource(R.string.settings_syncing),
                    modifier = Modifier.padding(start = LifeLogTheme.spacing.small),
                )
            } else {
                Text(text = stringResource(R.string.settings_sync_now))
            }
        }
        OutlinedButton(
            onClick = { onAction(SettingsAction.OnSignOutClick) },
            enabled = !state.isAccountBusy,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) {
            if (state.isSigningOut) {
                ButtonProgress()
            } else {
                Text(text = stringResource(R.string.settings_sign_out))
            }
        }
    }
}

@Composable
private fun ButtonProgress() {
    CircularProgressIndicator(modifier = Modifier.size(ButtonProgressSize), strokeWidth = ButtonProgressStrokeWidth)
}

@Composable
private fun ReminderSection(
    state: SettingsState,
    onAction: (SettingsAction) -> Unit,
) {
    SettingsSection(titleRes = R.string.settings_reminder_section) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = state.isReminderEnabled,
                        enabled = state.isReminderToggleEnabled,
                        role = Role.Switch,
                        onValueChange = { onAction(SettingsAction.OnReminderToggle(it)) },
                    ).padding(vertical = LifeLogTheme.spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.settings_reminder_title), style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = stringResource(R.string.settings_reminder_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // The row handles the toggle, so the switch only shows it.
            Switch(
                checked = state.isReminderEnabled,
                onCheckedChange = null,
                enabled = state.isReminderToggleEnabled,
                modifier = Modifier.padding(start = LifeLogTheme.spacing.medium),
            )
        }
        if (state.notificationPermission == PermissionState.PERMANENTLY_DENIED) {
            Text(
                text = stringResource(R.string.settings_reminder_blocked),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = { onAction(SettingsAction.OnOpenSettingsClick) },
                modifier = Modifier.padding(top = LifeLogTheme.spacing.small),
            ) {
                Text(text = stringResource(R.string.settings_open_settings))
            }
        }
    }
}

@get:StringRes
private val ThemePreference.labelRes: Int
    get() =
        when (this) {
            ThemePreference.SYSTEM -> R.string.settings_theme_system
            ThemePreference.LIGHT -> R.string.settings_theme_light
            ThemePreference.DARK -> R.string.settings_theme_dark
        }

@get:StringRes
private val AppLanguage.labelRes: Int
    get() =
        when (this) {
            AppLanguage.SYSTEM -> R.string.settings_language_system
            AppLanguage.KOREAN -> R.string.settings_language_korean
            AppLanguage.ENGLISH -> R.string.settings_language_english
        }

private val previewSignedOutState =
    SettingsState(
        account = AccountUi.SignedOut,
        notificationPermission = PermissionState.NOT_DETERMINED,
    )

private val previewSignedInState =
    SettingsState(
        themePreference = ThemePreference.DARK,
        language = AppLanguage.KOREAN,
        account = AccountUi.SignedIn(name = "MinGyu", email = "mingyu@example.com"),
        isReminderEnabled = true,
        notificationPermission = PermissionState.GRANTED,
    )

@Composable
private fun SettingsScreenPreview(
    state: SettingsState,
    darkTheme: Boolean = false,
) {
    LifeLogTheme(darkTheme = darkTheme) {
        SettingsScreen(state = state, onAction = {})
    }
}

@Preview(name = "Signed out")
@Composable
private fun SettingsSignedOutPreview() {
    SettingsScreenPreview(state = previewSignedOutState)
}

@Preview(name = "Signed out, dark")
@Composable
private fun SettingsSignedOutDarkPreview() {
    SettingsScreenPreview(state = previewSignedOutState, darkTheme = true)
}

@Preview(name = "Signed in")
@Composable
private fun SettingsSignedInPreview() {
    SettingsScreenPreview(state = previewSignedInState)
}

@Preview(name = "Signed in, dark")
@Composable
private fun SettingsSignedInDarkPreview() {
    SettingsScreenPreview(state = previewSignedInState, darkTheme = true)
}

@Preview(name = "Syncing")
@Composable
private fun SettingsSyncingPreview() {
    SettingsScreenPreview(state = previewSignedInState.copy(isSyncing = true))
}

@Preview(name = "Signing in")
@Composable
private fun SettingsSigningInPreview() {
    SettingsScreenPreview(state = previewSignedOutState.copy(isSigningIn = true))
}

@Preview(name = "Loading account")
@Composable
private fun SettingsLoadingAccountPreview() {
    SettingsScreenPreview(state = SettingsState())
}

@Preview(name = "Sign-out confirmation")
@Composable
private fun SettingsSignOutConfirmPreview() {
    SettingsScreenPreview(state = previewSignedInState.copy(isSignOutConfirmVisible = true))
}

@Preview(name = "Notifications blocked")
@Composable
private fun SettingsNotificationsBlockedPreview() {
    SettingsScreenPreview(state = previewSignedOutState.copy(notificationPermission = PermissionState.PERMANENTLY_DENIED))
}

@Preview(name = "Notifications blocked, dark")
@Composable
private fun SettingsNotificationsBlockedDarkPreview() {
    SettingsScreenPreview(
        state = previewSignedOutState.copy(notificationPermission = PermissionState.PERMANENTLY_DENIED),
        darkTheme = true,
    )
}

@Preview(name = "Notification rationale")
@Composable
private fun SettingsNotificationRationalePreview() {
    SettingsScreenPreview(
        state = previewSignedOutState.copy(notificationPermission = PermissionState.DENIED, isNotificationRationaleVisible = true),
    )
}
