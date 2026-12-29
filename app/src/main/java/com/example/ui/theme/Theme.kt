package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val TunisiaLightColorScheme = lightColorScheme(
    primary = MidnightNavy,
    onPrimary = Color.White,
    primaryContainer = SkyBlueLight,
    onPrimaryContainer = MidnightNavy,
    secondary = SkyBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCEAFB),
    onSecondaryContainer = DeepNavy,
    tertiary = TunisianGold,
    onTertiary = Color.White,
    tertiaryContainer = GoldContainerLight,
    onTertiaryContainer = Color(0xFF5E4300),
    background = PorcelainBg,
    onBackground = InkPrimary,
    surface = SurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = InkSecondary,
    outline = OutlineLight,
    outlineVariant = Color(0xFFE5ECF4),
    error = TunisiaRed,
    onError = Color.White,
    errorContainer = TunisiaRedLight,
    onErrorContainer = Color(0xFF7A091B),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF4F7FB),
    surfaceContainer = Color(0xFFEEF3F9),
    surfaceContainerHigh = Color(0xFFE6EDF6),
    surfaceContainerHighest = Color(0xFFDCE5F1)
)

private val TunisiaDarkColorScheme = darkColorScheme(
    primary = Color(0xFF93BAF5),
    onPrimary = Color(0xFF0A1D3D),
    primaryContainer = RoyalBlue,
    onPrimaryContainer = Color(0xFFE3EEFF),
    secondary = Color(0xFF76B4EE),
    onSecondary = Color(0xFF062542),
    secondaryContainer = Color(0xFF1A3554),
    onSecondaryContainer = Color(0xFFD1E7FF),
    tertiary = GoldBright,
    onTertiary = Color(0xFF312400),
    tertiaryContainer = GoldContainerDark,
    onTertiaryContainer = Color(0xFFF5E1A4),
    background = DarkCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1F2F48),
    error = Color(0xFFFF7A8F),
    onError = Color(0xFF4D0011),
    errorContainer = TunisiaRedDarkContainer,
    onErrorContainer = Color(0xFFFFD9DF),
    surfaceContainerLowest = Color(0xFF09101C),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = Color(0xFF162238),
    surfaceContainerHigh = Color(0xFF1C2C46),
    surfaceContainerHighest = Color(0xFF233554)
)

@Immutable
data class TunisiaExtendedColors(
    val gold: Color,
    val goldContainer: Color,
    val onGoldContainer: Color,
    val confirmed: Color,
    val confirmedContainer: Color,
    val onConfirmedContainer: Color,
    val nationalHoliday: Color,
    val nationalHolidayContainer: Color,
    val restDayBg: Color,
    val leave: Color,
    val leaveContainer: Color,
    val absence: Color,
    val absenceContainer: Color,
    val heroStart: Color,
    val heroEnd: Color
)

val LocalExtendedColors = staticCompositionLocalOf {
    TunisiaExtendedColors(
        gold = TunisianGold,
        goldContainer = GoldContainerLight,
        onGoldContainer = Color(0xFF5E4300),
        confirmed = ConfirmedGreen,
        confirmedContainer = ConfirmedGreenLight,
        onConfirmedContainer = Color(0xFF0C4A2C),
        nationalHoliday = TunisiaRed,
        nationalHolidayContainer = TunisiaRedLight,
        restDayBg = Color(0xFFF1F5F9),
        leave = LeaveColor,
        leaveContainer = Color(0xFFE7F6EC),
        absence = AbsenceColor,
        absenceContainer = Color(0xFFFFEFE6),
        heroStart = MidnightNavy,
        heroEnd = RoyalBlue
    )
}

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CalendrierTunisieTheme(
    darkTheme: Boolean,
    isArabic: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TunisiaDarkColorScheme else TunisiaLightColorScheme
    val extendedColors = if (darkTheme) {
        TunisiaExtendedColors(
            gold = GoldBright,
            goldContainer = GoldContainerDark,
            onGoldContainer = Color(0xFFF5E1A4),
            confirmed = Color(0xFF5DD39E),
            confirmedContainer = ConfirmedGreenDarkContainer,
            onConfirmedContainer = Color(0xFFADF0CF),
            nationalHoliday = Color(0xFFFF7A8F),
            nationalHolidayContainer = TunisiaRedDarkContainer,
            restDayBg = Color(0xFF141E30),
            leave = Color(0xFF4ADE80),
            leaveContainer = Color(0xFF132E20),
            absence = Color(0xFFFB923C),
            absenceContainer = Color(0xFF332012),
            heroStart = DeepNavy,
            heroEnd = RoyalBlue
        )
    } else {
        TunisiaExtendedColors(
            gold = TunisianGold,
            goldContainer = GoldContainerLight,
            onGoldContainer = Color(0xFF5E4300),
            confirmed = ConfirmedGreen,
            confirmedContainer = ConfirmedGreenLight,
            onConfirmedContainer = Color(0xFF0C4A2C),
            nationalHoliday = TunisiaRed,
            nationalHolidayContainer = TunisiaRedLight,
            restDayBg = Color(0xFFF0F4F9),
            leave = LeaveColor,
            leaveContainer = Color(0xFFE7F6EC),
            absence = AbsenceColor,
            absenceContainer = Color(0xFFFFEFE6),
            heroStart = MidnightNavy,
            heroEnd = RoyalBlue
        )
    }
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalExtendedColors provides extendedColors,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAppTypography(isArabic),
            shapes = AppShapes,
            content = content
        )
    }
}
