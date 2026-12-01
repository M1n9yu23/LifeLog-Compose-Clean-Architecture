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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.bossmg.android.lifelog.core.designsystem.theme.LifeLogTheme

/**
 * The app's flat card. The container color defaults to the theme surface, so it follows dark
 * mode; callers tint it (for example with a tone container) without restyling its shape.
 */
@Composable
fun LifeLogCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CardDefaults.cardColors(containerColor = containerColor)
    if (onClick == null) {
        Card(
            modifier = modifier,
            shape = LifeLogTheme.shapes.medium,
            colors = colors,
            border = border,
            content = content,
        )
    } else {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = LifeLogTheme.shapes.medium,
            colors = colors,
            border = border,
            content = content,
        )
    }
}

@Preview(name = "Light")
@Composable
private fun LifeLogCardPreview() {
    LifeLogTheme {
        LifeLogCard(containerColor = LifeLogTheme.toneColors.positiveContainer) {
            Text("Evening walk", modifier = Modifier.padding(LifeLogTheme.spacing.screenMargin))
        }
    }
}

@Preview(name = "Dark")
@Composable
private fun LifeLogCardDarkPreview() {
    LifeLogTheme(darkTheme = true) {
        LifeLogCard(onClick = {}) {
            Text("Evening walk", modifier = Modifier.padding(LifeLogTheme.spacing.screenMargin))
        }
    }
}
