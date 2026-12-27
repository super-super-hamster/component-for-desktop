package com.hamster.destop.component.parameter

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

data class FieldColors(
    val backgroundColor: Color,
    val borderColor: Color,
    val focusedBorderColor: Color,
    val errorBorderColor: Color,
    val textColor: Color,
    val hintColor: Color,
    val errorTextColor: Color = errorBorderColor
)

object FieldDefaults {
    val inputSize = DpSize(240.dp, 40.dp)
    val areaSize = DpSize(360.dp, 144.dp)
    val numberSize = DpSize(160.dp, 40.dp)
    val searchSize = DpSize(320.dp, 40.dp)

    fun colors(
        backgroundColor: Color = cardColor,
        borderColor: Color = controlOutline,
        focusedBorderColor: Color = blueLight,
        errorBorderColor: Color = redLight,
        textColor: Color = shadowColor,
        hintColor: Color = gray2Dark,
        errorTextColor: Color = if (errorBorderColor == redLight) errorLabel else errorBorderColor
    ) = FieldColors(backgroundColor, borderColor, focusedBorderColor, errorBorderColor, textColor, hintColor, errorTextColor)
}
