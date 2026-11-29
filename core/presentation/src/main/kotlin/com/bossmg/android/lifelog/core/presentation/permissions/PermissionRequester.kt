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
package com.bossmg.android.lifelog.core.presentation.permissions

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Talks to the platform for one [Permission]: asks, queries and opens the app settings.
 *
 * Obtained only through [rememberPermissionRequester], whose launcher is registered under a
 * saveable key, so a result that arrives after a rotation still reaches the new composition.
 */
class PermissionRequester internal constructor(
    private val activity: ComponentActivity,
    private val permission: Permission,
    private val manifestPermissions: List<String>,
    private val launcher: ActivityResultLauncher<Array<String>>,
    private val onNotGated: (PermissionState) -> Unit,
) {
    /** Shows the system dialog. Call it from an event handler or an effect, never during composition. */
    fun launch() {
        if (manifestPermissions.isEmpty()) {
            onNotGated(notGatedState())
        } else {
            launcher.launch(manifestPermissions.toTypedArray())
        }
    }

    fun currentState(): PermissionState {
        if (manifestPermissions.isEmpty()) return notGatedState()
        return resolveQueriedState(
            granted = manifestPermissions.any { activity.isGranted(it) },
            showRationale = manifestPermissions.any { activity.shouldShowRequestPermissionRationale(it) },
        )
    }

    /** Opens this app's settings page, the only route out of [PermissionState.PERMANENTLY_DENIED]. */
    fun openAppSettings() {
        activity.startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", activity.packageName, null),
            ),
        )
    }

    /**
     * Below API 33 notifications need no request, but the user can still switch them off in the
     * system settings, which only the settings screen can undo.
     */
    private fun notGatedState(): PermissionState =
        if (permission == Permission.NOTIFICATIONS && !NotificationManagerCompat.from(activity).areNotificationsEnabled()) {
            PermissionState.PERMANENTLY_DENIED
        } else {
            PermissionState.GRANTED
        }
}

@Composable
fun rememberPermissionRequester(
    permission: Permission,
    onResult: (PermissionState) -> Unit,
): PermissionRequester {
    val activity =
        LocalActivity.current as? ComponentActivity
            ?: error("rememberPermissionRequester requires a ComponentActivity host")
    val manifestPermissions = remember(permission) { permission.toManifestPermissions() }
    val currentOnResult by rememberUpdatedState(onResult)

    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            currentOnResult(
                if (results.isEmpty()) {
                    // Dismissed without an answer; the dialog will be shown again next time.
                    PermissionState.DENIED
                } else {
                    resolveStateAfterRequest(
                        granted = results.values.any { it },
                        showRationale = manifestPermissions.any { activity.shouldShowRequestPermissionRationale(it) },
                    )
                },
            )
        }

    return remember(activity, permission, launcher) {
        PermissionRequester(activity, permission, manifestPermissions, launcher) { state -> currentOnResult(state) }
    }
}

private fun Context.isGranted(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
