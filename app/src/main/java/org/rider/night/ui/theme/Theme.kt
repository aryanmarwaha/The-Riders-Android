package org.rider.night.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import org.rider.night.ui.theme.contants.CyberCyan
import org.rider.night.ui.theme.contants.ElectricCyan
import org.rider.night.ui.theme.contants.GraphiteSlate
import org.rider.night.ui.theme.contants.GunmetalCharcoal
import org.rider.night.ui.theme.contants.IceWhite
import org.rider.night.ui.theme.contants.KuroiBlack
import org.rider.night.ui.theme.contants.MidnightSlate
import org.rider.night.ui.theme.contants.ObsidianBlack
import org.rider.night.ui.theme.contants.SkyBlue
import org.rider.night.ui.theme.contants.SteelGray
import org.rider.night.ui.theme.contants.Teal
import org.rider.night.ui.theme.contants.Typography

private val DarkColorScheme = darkColorScheme(
    primary = CyberCyan,
    secondary = IceWhite,
    tertiary = SteelGray,

    onPrimary = ObsidianBlack,

    primaryContainer = ElectricCyan,
    secondaryContainer = MidnightSlate,
    tertiaryContainer = GunmetalCharcoal,

    onPrimaryContainer = SkyBlue,
    onSecondaryContainer = Teal,
    onTertiaryContainer = GraphiteSlate,

    background = ObsidianBlack,

    surfaceContainer = KuroiBlack
)

//private val LightColorScheme = lightColorScheme(
//    primary = Purple40,
//    secondary = PurpleGrey40,
//    tertiary = Pink40
//
//    /* Other default colors to override
//    background = Color(0xFFFFFBFE),
//    surface = Color(0xFFFFFBFE),
//    onPrimary = Color.White,
//    onSecondary = Color.White,
//    onTertiary = Color.White,
//    onBackground = Color(0xFF1C1B1F),
//    onSurface = Color(0xFF1C1B1F),
//    */
//)

@Composable
fun NightRiderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
//    val colorScheme = when {
//        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
//            val context = LocalContext.current
//            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
//        }
//
//        darkTheme -> DarkColorScheme
//        else -> LightColorScheme
//    }

    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}