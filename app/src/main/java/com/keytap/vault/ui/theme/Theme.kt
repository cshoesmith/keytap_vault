package com.keytap.vault.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Slate950 = Color(0xFF0B1120)
val Slate900 = Color(0xFF0F172A)
val Slate800 = Color(0xFF1E293B)
val Slate700 = Color(0xFF334155)
val Slate400 = Color(0xFF94A3B8)
val Slate100 = Color(0xFFF1F5F9)

val Sky400 = Color(0xFF38BDF8)
val Sky500 = Color(0xFF0EA5E9)
val Emerald400 = Color(0xFF34D399)
val Emerald900 = Color(0xFF064E3B)
val Amber400 = Color(0xFFFBBF24)
val Amber900 = Color(0xFF78350F)
val Rose400 = Color(0xFFFB7185)
val Rose900 = Color(0xFF881337)

private val KeyTapColorScheme = darkColorScheme(
    primary = Sky400,
    onPrimary = Slate950,
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Emerald400,
    onSecondary = Slate950,
    secondaryContainer = Emerald900,
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Amber400,
    onTertiary = Slate950,
    background = Slate950,
    onBackground = Slate100,
    surface = Slate900,
    onSurface = Slate100,
    surfaceVariant = Slate800,
    onSurfaceVariant = Slate400,
    outline = Slate700,
    error = Rose400,
    onError = Slate950,
    errorContainer = Rose900,
    onErrorContainer = Color(0xFFFFE4E6)
)

@Composable
fun KeyTapTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KeyTapColorScheme,
        content = content
    )
}
