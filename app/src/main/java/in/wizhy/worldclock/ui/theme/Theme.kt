package `in`.wizhy.worldclock.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class ClockExtendedColors(
  val dawnBadgeBackground: Color,
  val dawnBadgeForeground: Color,
  val dawnBadgeBorder: Color,
  val dawnAmbientGlow: Color,
  val dayBadgeBackground: Color,
  val dayBadgeForeground: Color,
  val dayBadgeBorder: Color,
  val dayAmbientGlow: Color,
  val duskBadgeBackground: Color,
  val duskBadgeForeground: Color,
  val duskBadgeBorder: Color,
  val duskAmbientGlow: Color,
  val nightBadgeBackground: Color,
  val nightBadgeForeground: Color,
  val nightBadgeBorder: Color,
  val nightAmbientGlow: Color,
  val localHeroStart: Color,
  val localHeroEnd: Color,
  val localHeroBorder: Color,
  val localHeroContent: Color,
  val localHeroSubtle: Color,
)

private val LightExtendedColors = ClockExtendedColors(
  dawnBadgeBackground = DawnBadgeBgLight,
  dawnBadgeForeground = DawnBadgeFgLight,
  dawnBadgeBorder = DawnBadgeBorderLight,
  dawnAmbientGlow = DawnAmbientGlowLight,
  dayBadgeBackground = DayBadgeBgLight,
  dayBadgeForeground = DayBadgeFgLight,
  dayBadgeBorder = DayBadgeBorderLight,
  dayAmbientGlow = DayAmbientGlowLight,
  duskBadgeBackground = DuskBadgeBgLight,
  duskBadgeForeground = DuskBadgeFgLight,
  duskBadgeBorder = DuskBadgeBorderLight,
  duskAmbientGlow = DuskAmbientGlowLight,
  nightBadgeBackground = NightBadgeBgLight,
  nightBadgeForeground = NightBadgeFgLight,
  nightBadgeBorder = NightBadgeBorderLight,
  nightAmbientGlow = NightAmbientGlowLight,
  localHeroStart = LocalCardStartLight,
  localHeroEnd = LocalCardEndLight,
  localHeroBorder = LocalCardBorderLight,
  localHeroContent = LocalCardContentLight,
  localHeroSubtle = LocalCardSubtleLight,
)

private val DarkExtendedColors = ClockExtendedColors(
  dawnBadgeBackground = DawnBadgeBgDark,
  dawnBadgeForeground = DawnBadgeFgDark,
  dawnBadgeBorder = DawnBadgeBorderDark,
  dawnAmbientGlow = DawnAmbientGlowDark,
  dayBadgeBackground = DayBadgeBgDark,
  dayBadgeForeground = DayBadgeFgDark,
  dayBadgeBorder = DayBadgeBorderDark,
  dayAmbientGlow = DayAmbientGlowDark,
  duskBadgeBackground = DuskBadgeBgDark,
  duskBadgeForeground = DuskBadgeFgDark,
  duskBadgeBorder = DuskBadgeBorderDark,
  duskAmbientGlow = DuskAmbientGlowDark,
  nightBadgeBackground = NightBadgeBgDark,
  nightBadgeForeground = NightBadgeFgDark,
  nightBadgeBorder = NightBadgeBorderDark,
  nightAmbientGlow = NightAmbientGlowDark,
  localHeroStart = LocalCardStartDark,
  localHeroEnd = LocalCardEndDark,
  localHeroBorder = LocalCardBorderDark,
  localHeroContent = LocalCardContentDark,
  localHeroSubtle = LocalCardSubtleDark,
)

val LocalClockColors = staticCompositionLocalOf { LightExtendedColors }

private val WorldClockLightColorScheme = lightColorScheme(
  primary = LightPrimary,
  onPrimary = LightOnPrimary,
  primaryContainer = LightPrimaryContainer,
  onPrimaryContainer = LightOnPrimaryContainer,
  secondary = LightSecondary,
  onSecondary = LightOnSecondary,
  secondaryContainer = LightSecondaryContainer,
  onSecondaryContainer = LightOnSecondaryContainer,
  tertiary = LightTertiary,
  onTertiary = LightOnTertiary,
  tertiaryContainer = LightTertiaryContainer,
  onTertiaryContainer = LightOnTertiaryContainer,
  background = LightBackground,
  onBackground = LightOnBackground,
  surface = LightSurface,
  onSurface = LightOnSurface,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightOnSurfaceVariant,
  surfaceContainerLow = LightSurfaceContainerLow,
  surfaceContainer = LightSurfaceContainer,
  surfaceContainerHigh = LightSurfaceContainerHigh,
  outline = LightOutline,
  outlineVariant = LightOutlineVariant,
  error = LightError,
  onError = LightOnError,
  errorContainer = LightErrorContainer,
  onErrorContainer = LightOnErrorContainer,
)

private val WorldClockDarkColorScheme = darkColorScheme(
  primary = DarkPrimary,
  onPrimary = DarkOnPrimary,
  primaryContainer = DarkPrimaryContainer,
  onPrimaryContainer = DarkOnPrimaryContainer,
  secondary = DarkSecondary,
  onSecondary = DarkOnSecondary,
  secondaryContainer = DarkSecondaryContainer,
  onSecondaryContainer = DarkOnSecondaryContainer,
  tertiary = DarkTertiary,
  onTertiary = DarkOnTertiary,
  tertiaryContainer = DarkTertiaryContainer,
  onTertiaryContainer = DarkOnTertiaryContainer,
  background = DarkBackground,
  onBackground = DarkOnBackground,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  surfaceContainerLow = DarkSurfaceContainerLow,
  surfaceContainer = DarkSurfaceContainer,
  surfaceContainerHigh = DarkSurfaceContainerHigh,
  outline = DarkOutline,
  outlineVariant = DarkOutlineVariant,
  error = DarkError,
  onError = DarkOnError,
  errorContainer = DarkErrorContainer,
  onErrorContainer = DarkOnErrorContainer,
)

@Composable
fun WorldClockTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) WorldClockDarkColorScheme else WorldClockLightColorScheme
  val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

  CompositionLocalProvider(LocalClockColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = WorldClockTypography,
      content = content,
    )
  }
}
