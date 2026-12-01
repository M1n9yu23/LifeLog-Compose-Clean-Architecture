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

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Raw palette. Internal on purpose: screens read colors from the theme, never from here.

internal val LightColorScheme =
    lightColorScheme(
        primary = Color(0xFF6A5600),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDDB3),
        onPrimaryContainer = Color(0xFF211A00),
        secondary = Color(0xFF635C42),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFEFE2C6),
        onSecondaryContainer = Color(0xFF1F1B0A),
        tertiary = Color(0xFF406600),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFBFEE82),
        onTertiaryContainer = Color(0xFF0D2000),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = Color(0xFFFFF8F0),
        onBackground = Color(0xFF1E1B10),
        surface = Color(0xFFFFF8F0),
        onSurface = Color(0xFF1E1B10),
        surfaceVariant = Color(0xFFEEE2CF),
        onSurfaceVariant = Color(0xFF4C4533),
        outline = Color(0xFF7E7358),
        outlineVariant = Color(0xFFD1C5A8),
        inverseSurface = Color(0xFF333026),
        inverseOnSurface = Color(0xFFF8F1DE),
        inversePrimary = Color(0xFFD9B86A),
    )

internal val DarkColorScheme =
    darkColorScheme(
        primary = Color(0xFFD9B86A),
        onPrimary = Color(0xFF382D00),
        primaryContainer = Color(0xFF514200),
        onPrimaryContainer = Color(0xFFFFDDB3),
        secondary = Color(0xFFD1BF89),
        onSecondary = Color(0xFF362E18),
        secondaryContainer = Color(0xFF4B4430),
        onSecondaryContainer = Color(0xFFEFE2C6),
        tertiary = Color(0xFFA4D474),
        onTertiary = Color(0xFF1B3700),
        tertiaryContainer = Color(0xFF2D4E00),
        onTertiaryContainer = Color(0xFFBFEE82),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = Color(0xFF161311),
        onBackground = Color(0xFFEAE2CE),
        surface = Color(0xFF161311),
        onSurface = Color(0xFFEAE2CE),
        surfaceVariant = Color(0xFF4C4533),
        onSurfaceVariant = Color(0xFFCFC5A9),
        outline = Color(0xFF9B8F73),
        outlineVariant = Color(0xFF4C4533),
        inverseSurface = Color(0xFFE2DCC8),
        inverseOnSurface = Color(0xFF333026),
        inversePrimary = Color(0xFF6A5600),
    )

internal val LightToneColors =
    ToneColors(
        positiveContainer = Color(0xFFFFF3C4),
        positiveOutline = Color(0xFFE8C66A),
        neutralContainer = Color(0xFFDDFFC2),
        neutralOutline = Color(0xFF9ACD6A),
        negativeContainer = Color(0xFFFFD9CC),
        negativeOutline = Color(0xFFE89880),
        informativeContainer = Color(0xFFF0EBFF),
        informativeOutline = Color(0xFFC8B8EF),
    )

internal val DarkToneColors =
    ToneColors(
        positiveContainer = Color(0xFF4A3800),
        positiveOutline = Color(0xFF8A6B20),
        neutralContainer = Color(0xFF1C3700),
        neutralOutline = Color(0xFF3E6818),
        negativeContainer = Color(0xFF4A1C10),
        negativeOutline = Color(0xFF8B3C28),
        informativeContainer = Color(0xFF281E48),
        informativeOutline = Color(0xFF483880),
    )
