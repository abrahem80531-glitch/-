package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.AccentTheme
import com.example.domain.AppFontChoice
import com.example.domain.AppLanguage

data class PulseAccentColors(
    val primary: Color,
    val secondary: Color,
    val container: Color
)

val LocalPulseAccent = staticCompositionLocalOf {
    PulseAccentColors(
        primary = EmeraldPrimary,
        secondary = EmeraldSecondary,
        container = EmeraldContainer
    )
}

private val PulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PulseTapTheme(
    accentTheme: AccentTheme = AccentTheme.EMERALD_PULSE,
    fontChoice: AppFontChoice = AppFontChoice.CAIRO,
    language: AppLanguage = AppLanguage.AR,
    content: @Composable () -> Unit
) {
    val accent = when (accentTheme) {
        AccentTheme.EMERALD_PULSE -> PulseAccentColors(EmeraldPrimary, EmeraldSecondary, EmeraldContainer)
        AccentTheme.SOLAR_AMBER -> PulseAccentColors(AmberPrimary, AmberSecondary, AmberContainer)
        AccentTheme.PLASMA_CYAN -> PulseAccentColors(CyanPrimary, CyanSecondary, CyanContainer)
        AccentTheme.CRIMSON_CORE -> PulseAccentColors(CrimsonPrimary, CrimsonSecondary, CrimsonContainer)
    }

    val colorScheme = darkColorScheme(
        primary = accent.primary,
        onPrimary = ObsidianNight,
        primaryContainer = accent.container,
        onPrimaryContainer = TextPrimary,
        secondary = accent.secondary,
        onSecondary = ObsidianNight,
        secondaryContainer = TacticalSurfaceElevated,
        onSecondaryContainer = TextPrimary,
        tertiary = accent.secondary,
        background = ObsidianNight,
        onBackground = TextPrimary,
        surface = DeepCarbon,
        onSurface = TextPrimary,
        surfaceVariant = TacticalSurface,
        onSurfaceVariant = TextSecondary,
        outline = TacticalBorder,
        error = StatusError,
        onError = TextPrimary
    )

    val layoutDirection = if (language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalPulseAccent provides accent,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildPulseTypography(fontChoice),
            shapes = PulseShapes,
            content = content
        )
    }
}
