/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.etaalarm.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF9ED7C7),
    onPrimary = androidx.compose.ui.graphics.Color(0xFF173A3B),
    primaryContainer = androidx.compose.ui.graphics.Color(0xFF28504D),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFD8F3E9),
    secondary = androidx.compose.ui.graphics.Color(0xFFE6B875),
    background = androidx.compose.ui.graphics.Color(0xFF101B1B),
    onBackground = androidx.compose.ui.graphics.Color(0xFFE7F0ED),
    surface = androidx.compose.ui.graphics.Color(0xFF1B2928),
    onSurface = androidx.compose.ui.graphics.Color(0xFFE7F0ED),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFF344542),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFB7C9C3),
)

private val LightColorScheme = lightColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF176C68),
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = androidx.compose.ui.graphics.Color(0xFFB9E6D6),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFF173A3B),
    secondary = androidx.compose.ui.graphics.Color(0xFFB87943),
    background = androidx.compose.ui.graphics.Color(0xFFF3F2EC),
    onBackground = androidx.compose.ui.graphics.Color(0xFF172A2B),
    surface = androidx.compose.ui.graphics.Color(0xFFFFFEFA),
    onSurface = androidx.compose.ui.graphics.Color(0xFF173A3B),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFE8F2EE),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF526461),
)

@Composable
fun ETAAlarmTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

