package com.markq.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.markq.core.MarkColor
import com.markq.core.UiThemeDefaults

data class MarkQUiColors(
    val bar: Color,
    val onBar: Color,
    val background: Color,
    val onBackground: Color,
    val fab: Color,
    val onFab: Color,
    val cardBorder: Color,
)

val LocalMarkQUiColors = staticCompositionLocalOf {
    MarkQUiColors(
        bar = hexToColor(UiThemeDefaults.BAR, UiThemeDefaults.BAR),
        onBar = onColorFor(UiThemeDefaults.BAR),
        background = hexToColor(UiThemeDefaults.BACKGROUND, UiThemeDefaults.BACKGROUND),
        onBackground = onColorFor(UiThemeDefaults.BACKGROUND),
        fab = hexToColor(UiThemeDefaults.FAB, UiThemeDefaults.FAB),
        onFab = onColorFor(UiThemeDefaults.FAB),
        cardBorder = hexToColor(UiThemeDefaults.CARD_BORDER, UiThemeDefaults.CARD_BORDER),
    )
}

private val Ink = Color(0xFF14221C)

internal fun hexToColor(hex: String?, fallback: String): Color {
    val argb = MarkColor.parseArgb(hex) ?: MarkColor.parseArgb(fallback)!!
    return Color(argb.toInt())
}

internal fun onColorFor(hex: String?, fallback: String = UiThemeDefaults.BACKGROUND): Color {
    val resolved = MarkColor.normalize(hex) ?: fallback
    return if (MarkColor.isLight(resolved)) Ink else Color.White
}

/**
 * MarkQ screens follow the host [MaterialTheme] (timetable theme color, light/dark,
 * and component colors). Saved MarkQ bar/background/FAB colors are ignored.
 */
@Composable
fun MarkQTheme(
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val ui = MarkQUiColors(
        bar = scheme.primary,
        onBar = scheme.onPrimary,
        background = scheme.background,
        onBackground = scheme.onBackground,
        fab = scheme.primary,
        onFab = scheme.onPrimary,
        cardBorder = scheme.primary,
    )
    CompositionLocalProvider(LocalMarkQUiColors provides ui, content = content)
}
