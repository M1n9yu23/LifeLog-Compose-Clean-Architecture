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
package com.bossmg.android.lifelog.core.designsystem.component

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.bossmg.android.lifelog.core.designsystem.theme.LifeLogTheme

/** Asks the user to confirm an action that cannot be undone from the same screen. */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
        text = { Text(text = message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = { Button(onClick = onConfirm) { Text(confirmText) } },
        dismissButton = { FilledTonalButton(onClick = onDismiss) { Text(dismissText) } },
        containerColor = MaterialTheme.colorScheme.surface,
    )
}

@Preview(name = "Light")
@Composable
private fun ConfirmDialogPreview() {
    LifeLogTheme {
        ConfirmDialog(
            title = "Sign out",
            message = "Entries that have not been synced will be removed from this device.",
            confirmText = "Sign out",
            dismissText = "Cancel",
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "Dark")
@Composable
private fun ConfirmDialogDarkPreview() {
    LifeLogTheme(darkTheme = true) {
        ConfirmDialog(
            title = "Sign out",
            message = "Entries that have not been synced will be removed from this device.",
            confirmText = "Sign out",
            dismissText = "Cancel",
            onConfirm = {},
            onDismiss = {},
        )
    }
}
