package com.hamster.destop.component.parameter

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** 默认跟随 MaterialTheme。可由应用通过 CompositionLocalProvider 显式设置窗口或局部偏好。 */
@Immutable
data class ComponentStyle(
    val dark: Boolean = false,
    val highContrast: Boolean = false,
    val reduceMotion: Boolean = false,
    val reduceTransparency: Boolean = false
) {
    val text = when {
        highContrast -> if (dark) Color.White else Color.Black
        dark -> gray6Light
        else -> shadowColor
    }
    val secondary = if (highContrast) text else if (dark) gray4Light else gray2Dark
    val adjacentMonthText = when {
        highContrast -> if (dark) gray2Light else gray2Dark
        dark -> grayDark
        else -> grayLight
    }
    val surface = if (dark) gray6Dark else cardColor
    val panel = if (dark) gray5Dark else cardColor
    val track = if (dark) gray4Dark else gray5Light
    val hover = if (dark) gray3Dark else gray5Light
    val pressed = if (dark) gray2Dark else gray4Light
    val divider = if (dark) gray2Dark else gray4Light
    val outline = if (highContrast) secondary else if (dark) gray2Light else controlOutline
    val accent = when {
        highContrast -> if (dark) Color(0xFFB0DBFF) else Color(0xFF004C99)
        dark -> Color(0xFF79BDFF)
        else -> controlAccent
    }
    val focus = if (dark || highContrast) accent else blueLight
    val confirmButton = if (dark) greenDark else greenLight
    val danger = if (dark) Color(0xFFFFA9A9) else errorLabel
    val errorBorder = if (dark || highContrast) danger else redLight
    val unchecked = if (highContrast) outline else if (dark) gray2Dark else uncheckedControlColor
    val iconFilter get() = if (dark || highContrast) androidx.compose.ui.graphics.ColorFilter.tint(text) else null

    fun fields() = FieldColors(surface, outline, focus, errorBorder, text, secondary, danger)

    fun duration(millis: Int) = if (reduceMotion) 0 else millis
}

val LocalComponentStyle = staticCompositionLocalOf<ComponentStyle?> { null }

val componentStyle: ComponentStyle
    @Composable get() {
        LocalComponentStyle.current?.let { return it }
        val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        return remember(dark) { ComponentStyle(dark = dark) }
    }
