package com.ryko.otakupagestudio.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Ink = Color(0xFF111318)
private val Paper = Color(0xFFF4F3EF)
private val Cyan = Color(0xFF67D7EE)

@Composable
fun OtakuTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = if (dark) darkColorScheme(
        primary = Cyan,
        background = Ink,
        surface = Color(0xFF191D23),
        surfaceContainer = Color(0xFF20252C)
    ) else lightColorScheme(
        primary = Color(0xFF17677A),
        background = Paper,
        surface = Color(0xFFFFFEFA),
        surfaceContainer = Color(0xFFE9E8E2)
    )
    MaterialTheme(colorScheme = colors, content = content)
}
