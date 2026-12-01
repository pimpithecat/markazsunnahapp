package com.alfaazplus.sunnah.ui.theme.colors

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

class ThemeDefaultColors : BaseColors() {
    override fun lightColors(): ColorScheme {
        return lightColorScheme(
            primary = Color(0xFF041E42),
            onPrimary = Color(0xFFFFFFFF),

            primaryContainer = Color(0xFFD7E3F7),
            onPrimaryContainer = Color(0xFF001B3D),

            secondary = Color(0xFFC5A572),
            onSecondary = Color(0xFF2E2410),

            secondaryContainer = Color(0xFFF3E3C3),
            onSecondaryContainer = Color(0xFF2A2000),

            tertiary = Color(0xFF9C3E00),
            onTertiary = Color(0xFFFFFFFF),

            tertiaryContainer = Color(0xFFFFDCCB),
            onTertiaryContainer = Color(0xFF321200),

            error = Color(0xFFBA1A1A),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),

            background = Color(0xFFFAFAFA),
            onBackground = Color(0xFF111111),

            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF1B1B1F),

            surfaceVariant = Color(0xFFE2E3E7),
            onSurfaceVariant = Color(0xFF44464F),

            surfaceContainerLow = Color(0xFFFFFFFF),
            surfaceContainer = Color(0xFFFFFFFF),

            inverseSurface = Color(0xFF303034),
            inverseOnSurface = Color(0xFFF2F0F4),

            inversePrimary = Color(0xFFA9C4E8),
        )
    }

    override fun darkColors(): ColorScheme {
        return darkColorScheme(

            primary = Color(0xFFA9C4E8),

            onPrimary = Color(0xFF0A2A50),

            primaryContainer = Color(0xFF1B3557),
            onPrimaryContainer = Color(0xFFD7E3F7),

            secondary = Color(0xFFE0C48F),
            onSecondary = Color(0xFF3A2E12),

            secondaryContainer = Color(0xFF4A3B1C),
            onSecondaryContainer = Color(0xFFF3E3C3),

            tertiary = Color(0xFF9C3E00),
            onTertiary = Color(0xFFFFFFFF),

            tertiaryContainer = Color(0xFF6D2C01),
            onTertiaryContainer = Color(0xFFFFDCCB),

            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),

            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),

            background = Color(0xFF101010),
            onBackground = Color(0xFFE5E5E5),

            surface = Color(0xFF1A1A1A),
            onSurface = Color(0xFFE5E5E5),

            surfaceVariant = Color(0xFF30343A),
            onSurfaceVariant = Color(0xFFC6C6CC),

            surfaceContainerLow = Color(0xFF161616),
            surfaceContainer = Color(0xFF242424),

            inverseSurface = Color(0xFFE5E5E5),
            inverseOnSurface = Color(0xFF1A1A1A),

            inversePrimary = Color(0xFF041E42),
        )
    }
}
