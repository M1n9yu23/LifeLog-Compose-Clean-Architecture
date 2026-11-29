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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import com.bossmg.android.lifelog.core.designsystem.theme.LifeLogTheme

/** A borderless text input with a placeholder, for writing directly on the page. */
@Composable
fun LifeLogTextField(
    state: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.Default,
) {
    BasicTextField(
        state = state,
        modifier = modifier.fillMaxWidth(),
        lineLimits = lineLimits,
        textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorator = { innerTextField ->
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopStart) {
                if (state.text.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = textStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                innerTextField()
            }
        },
    )
}

@Preview(name = "Placeholder")
@Composable
private fun LifeLogTextFieldPreview() {
    LifeLogTheme {
        LifeLogTextField(state = TextFieldState(), placeholder = "Title")
    }
}

@Preview(name = "Filled, dark")
@Composable
private fun LifeLogTextFieldDarkPreview() {
    LifeLogTheme(darkTheme = true) {
        LifeLogTextField(
            state = TextFieldState("A quiet evening walk along the river."),
            placeholder = "Title",
            textStyle = MaterialTheme.typography.titleLarge,
        )
    }
}
