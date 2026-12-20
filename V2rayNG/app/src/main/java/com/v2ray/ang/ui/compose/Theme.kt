package com.v2ray.ang.ui.compose

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.v2ray.ang.AppConfig
import com.v2ray.ang.handler.MmkvManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Hydra Brand Palette (Design System)
val HydraTeal = Color(0xFF14B8A6)
val HydraTealSoft = Color(0xFFE6F7F5)
val HydraOrange = Color(0xFFF05A36)
val HydraOrangeSoft = Color(0xFFFFEFEA)
val HydraIndigo = Color(0xFF4F63E6)
val HydraAmber = Color(0xFFF59E0B)
val HydraAmberSoft = Color(0xFFFFF8E6)
val HydraBlueSoft = Color(0xFFEBF4FF)
val HydraCardLight = Color(0xFFFFFFFF)
val HydraBorderLight = Color(0xFFE6ECF4)

private val LightColor = lightColorScheme(
    primary = Color(0xFF4F63E6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE3E7FD),
    onPrimaryContainer = Color(0xFF0E1B6B),
    secondary = HydraTeal,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = HydraTealSoft,
    onSecondaryContainer = Color(0xFF00382F),
    tertiary = HydraOrange,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = HydraOrangeSoft,
    onTertiaryContainer = Color(0xFF5C1505),
    error = Color(0xFFDC2626),
    errorContainer = Color(0xFFFFDAD6),
    onError = Color(0xFFFFFFFF),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF4F7FA),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE8EEF5),
    onSurfaceVariant = Color(0xFF64748B),
    outline = Color(0xFF94A3B8),
    outlineVariant = HydraBorderLight,
    inverseSurface = Color(0xFF14233B),
    inverseOnSurface = Color(0xFFE8F0FA),
    inversePrimary = Color(0xFFB4BEFF),
    scrim = Color(0xFF000000),
    surfaceTint = HydraTeal,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE8EEF7),
    surfaceContainerHighest = Color(0xFFE1E8F3),
)

private val DarkColor = darkColorScheme(
    primary = Color(0xFF7CC4FF),
    onPrimary = Color(0xFF00263F),
    primaryContainer = Color(0xFF0F3A5F),
    onPrimaryContainer = Color(0xFFCDE8FF),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF002621),
    secondaryContainer = Color(0xFF0F3D38),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = HydraOrange,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF5A1D10),
    onTertiaryContainer = Color(0xFFFFDAD2),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onError = Color(0xFF690005),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF050A14),
    onBackground = Color(0xFFE8F0FA),
    surface = Color(0xFF0A1220),
    onSurface = Color(0xFFE8F0FA),
    surfaceVariant = Color(0xFF1B2B45),
    onSurfaceVariant = Color(0xFF9FB3CC),
    outline = Color(0xFF4A6A94),
    outlineVariant = Color(0xFF1F3454),
    inverseSurface = Color(0xFFE8F0FA),
    inverseOnSurface = Color(0xFF0A1220),
    inversePrimary = Color(0xFF0B3A66),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF2DD4BF),
    surfaceContainerLowest = Color(0xFF030710),
    surfaceContainerLow = Color(0xFF0A1424),
    surfaceContainer = Color(0xFF0E1A2E),
    surfaceContainerHigh = Color(0xFF13223A),
    surfaceContainerHighest = Color(0xFF192B47),
)

// Semantic Colors
val colorPing = Color(0xFF10B981)
val colorPingRed = Color(0xFFEF4444)
val colorConfigType = Color(0xFF0EA5E9)
val colorFabActive = HydraTeal
val colorFabInactiveLight = Color(0xFF94A3B8)
val colorFabInactiveDark = Color(0xFF4A5A70)
val dividerColorLight = Color(0xFFE2E8F0)
val dividerColorDark = Color(0xFF1B2B45)

// Glass look: clean white surface in light mode, translucent in dark mode
val glassFillDark = Color(0x14FFFFFF)
val glassFillLight = Color(0xFAFFFFFF)
val glassBorderTopDark = Color(0x4DFFFFFF)
val glassBorderBottomDark = Color(0x14FFFFFF)
val glassBorderTopLight = Color(0xFFE2E8F0)
val glassBorderBottomLight = Color(0xFFE2E8F0)

val backgroundGradientDark = listOf(
    Color(0xFF0B1A33),
    Color(0xFF060D1B),
    Color(0xFF02050C)
)
val backgroundGradientLight = listOf(
    Color(0xFFEBF7F5),
    Color(0xFFF4F7FA),
    Color(0xFFF0F4F9)
)

// Toast Colors 85%
val toastNormalBgLight = Color(0xD9353A3E)
val toastNormalBgDark = Color(0xD94A4F54)
val toastSuccessBg = Color(0xD910B981)
val toastErrorBg = Color(0xD9DC2626)
val toastInfoBg = Color(0xD93F51B5)
val toastIconCircleBg = Color(0x33FFFFFF)
val toastTextColor = Color.White

object ThemeManager {
    private val _themeMode = MutableStateFlow(
        MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "1") ?: "1"
    )
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _dynamicColorEnabled = MutableStateFlow(
        MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, false)
    )
    val dynamicColorEnabled: StateFlow<Boolean> = _dynamicColorEnabled.asStateFlow()

    fun setThemeMode(mode: String) {
        MmkvManager.encodeSettings(AppConfig.PREF_UI_MODE_NIGHT, mode)
        _themeMode.value = mode
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        MmkvManager.encodeSettings(AppConfig.PREF_DYNAMIC_COLOR, enabled)
        _dynamicColorEnabled.value = enabled
    }

    fun refresh() {
        _themeMode.value =
            MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "1") ?: "1"
        _dynamicColorEnabled.value =
            MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, false)
    }
}

@Composable
fun resolveDarkTheme(): Boolean {
    val mode by ThemeManager.themeMode.collectAsState()
    return when (mode) {
        "1" -> false
        "2" -> true
        else -> isSystemInDarkTheme()
    }
}

val LocalDarkTheme = compositionLocalOf { false }

@Composable
fun AppTheme(
    darkTheme: Boolean = resolveDarkTheme(),
    content: @Composable () -> Unit
) {
    val dynamicColor by ThemeManager.dynamicColorEnabled.collectAsState()
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColor
        else -> LightColor
    }
    val snackbarController = rememberAppSnackbarController()

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalDarkTheme provides darkTheme,
        LocalAppSnackbar provides snackbarController
    ) {
        MaterialTheme(colorScheme = colorScheme) {
            Box(modifier = Modifier.fillMaxSize()) {
                AppSnackbarBridge(controller = snackbarController)
                content()
                AppSnackbarHost(hostState = snackbarController.hostState)
            }
        }
    }
}
