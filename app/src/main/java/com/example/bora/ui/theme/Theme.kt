package com.example.bora.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Background = Color(0xFFF7F5EF)
val Surface = Color(0xFFFFFFFF)
val Ink = Color(0xFF203B32)
val Muted = Color(0xFF59665F)
val Accent = Color(0xFF27634C)
val Soft = Color(0xFFE4EDDF)
val Border = Color(0xFFD5DED2)

private val BoraColors = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    secondaryContainer = Soft,
    onSecondaryContainer = Ink,
    background = Background,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = Soft,
    onSurfaceVariant = Muted,
    outline = Border,
    outlineVariant = Border,
)

@Composable
fun BoraTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = BoraColors, content = content)
}
