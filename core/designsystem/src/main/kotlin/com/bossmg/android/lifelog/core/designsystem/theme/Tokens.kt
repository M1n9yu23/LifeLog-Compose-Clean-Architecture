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
package com.bossmg.android.lifelog.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Spacing named by role, so a value can change without lying about its name. */
@Immutable
data class Spacing(
    val extraSmall: Dp = 4.dp,
    val small: Dp = 8.dp,
    val medium: Dp = 12.dp,
    val screenMargin: Dp = 16.dp,
    val section: Dp = 24.dp,
)

/**
 * Container and outline colors for content that carries a sentiment tone.
 *
 * Material 3 has no slot for categorical tones, so this is the one custom color holder: four
 * generic roles (positive, neutral, negative, informative) that any feature can map its own
 * categories onto.
 */
@Immutable
data class ToneColors(
    val positiveContainer: Color,
    val positiveOutline: Color,
    val neutralContainer: Color,
    val neutralOutline: Color,
    val negativeContainer: Color,
    val negativeOutline: Color,
    val informativeContainer: Color,
    val informativeOutline: Color,
)

internal val LocalSpacing = staticCompositionLocalOf { Spacing() }
internal val LocalToneColors = staticCompositionLocalOf { LightToneColors }
