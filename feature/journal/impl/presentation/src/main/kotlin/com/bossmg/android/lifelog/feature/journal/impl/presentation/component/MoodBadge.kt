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
package com.bossmg.android.lifelog.feature.journal.impl.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bossmg.android.lifelog.core.designsystem.theme.LifeLogTheme
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import com.bossmg.android.lifelog.feature.journal.impl.presentation.icon
import com.bossmg.android.lifelog.feature.journal.impl.presentation.labelRes

/** The size of a mood icon set inline with body text. */
private val InlineMoodIconSize = 16.dp

/**
 * The icon of [mood]. Decorative by default: it is almost always shown next to the mood's
 * label, so a description would be read twice.
 */
@Composable
internal fun MoodIcon(
    mood: Mood,
    modifier: Modifier = Modifier,
    size: Dp = InlineMoodIconSize,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    contentDescription: String? = null,
) {
    Icon(
        imageVector = mood.icon,
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        tint = tint,
    )
}

/** A mood's icon followed by its label, as an entry shows the mood it was written in. */
@Composable
internal fun MoodBadge(
    mood: Mood,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LifeLogTheme.spacing.extraSmall),
    ) {
        MoodIcon(mood = mood)
        Text(
            text = stringResource(mood.labelRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(name = "Every mood")
@Composable
private fun MoodBadgePreview() {
    LifeLogTheme {
        Surface {
            Column(verticalArrangement = Arrangement.spacedBy(LifeLogTheme.spacing.extraSmall)) {
                Mood.entries.forEach { MoodBadge(mood = it) }
            }
        }
    }
}

@Preview(name = "Dark")
@Composable
private fun MoodBadgeDarkPreview() {
    LifeLogTheme(darkTheme = true) {
        Surface { MoodBadge(mood = Mood.JOY) }
    }
}
