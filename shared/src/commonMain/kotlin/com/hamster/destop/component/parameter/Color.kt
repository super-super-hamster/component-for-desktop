package com.hamster.destop.component.parameter

import androidx.compose.ui.graphics.Color

const val redLight_hex = 0xFF383C
const val redDark_hex = 0xFF4245
const val orangeLight_hex = 0xFF8D28
const val orangeDark_hex = 0xFF9230
const val yellowLight_hex = 0xFFCC00
const val yellowDark_hex = 0xFFD600
const val greenLight_hex = 0x34C759
const val greenDark_hex = 0x30D158
const val mintLight_hex = 0x00C8B3
const val mintDark_hex = 0x00DAC3
const val tealLight_hex = 0x00C3D0
const val tealDark_hex = 0x00D2E0
const val cyanLight_hex = 0x00C0E8
const val cyanDark_hex = 0x3CD3FE
const val blueLight_hex = 0x0088FF
const val blueDark_hex = 0x0091FF
const val indigoLight_hex = 0x6155F5
const val indigoDark_hex = 0x6D7CFF
const val purpleLight_hex = 0xCB30E0
const val purpleDark_hex = 0xDB34F2
const val pinkLight_hex = 0xFF2D55
const val pinkDark_hex = 0xFF375F
const val brownLight_hex = 0xAC7F5E
const val brownDark_hex = 0xB78A66

// 系统灰使用不透明 ARGB 值，可直接传给 Color。
const val grayLight_hex = 0xFF8E8E93
const val grayDark_hex = 0xFF8E8E93
const val gray2Light_hex = 0xFFAEAEB2
const val gray2Dark_hex = 0xFF636366
const val gray3Light_hex = 0xFFC7C7CC
const val gray3Dark_hex = 0xFF48484A
const val gray4Light_hex = 0xFFD1D1D6
const val gray4Dark_hex = 0xFF3A3A3C
const val gray5Light_hex = 0xFFE5E5EA
const val gray5Dark_hex = 0xFF2C2C2E
const val gray6Light_hex = 0xFFF2F2F7
const val gray6Dark_hex = 0xFF1C1C1E

const val shadow_hex = gray4Dark_hex
const val card_hex = gray6Light_hex

// 组件直接使用不透明的 Color，保留原有数值常量供需要 RGB / ARGB 的调用方使用。
private fun opaqueRgb(rgb: Int) = Color(rgb).copy(alpha = 1f)

val redLight = opaqueRgb(redLight_hex)
val redDark = opaqueRgb(redDark_hex)
val orangeLight = opaqueRgb(orangeLight_hex)
val orangeDark = opaqueRgb(orangeDark_hex)
val yellowLight = opaqueRgb(yellowLight_hex)
val yellowDark = opaqueRgb(yellowDark_hex)
val greenLight = opaqueRgb(greenLight_hex)
val greenDark = opaqueRgb(greenDark_hex)
val mintLight = opaqueRgb(mintLight_hex)
val mintDark = opaqueRgb(mintDark_hex)
val tealLight = opaqueRgb(tealLight_hex)
val tealDark = opaqueRgb(tealDark_hex)
val cyanLight = opaqueRgb(cyanLight_hex)
val cyanDark = opaqueRgb(cyanDark_hex)
val blueLight = opaqueRgb(blueLight_hex)
val blueDark = opaqueRgb(blueDark_hex)
val indigoLight = opaqueRgb(indigoLight_hex)
val indigoDark = opaqueRgb(indigoDark_hex)
val purpleLight = opaqueRgb(purpleLight_hex)
val purpleDark = opaqueRgb(purpleDark_hex)
val pinkLight = opaqueRgb(pinkLight_hex)
val pinkDark = opaqueRgb(pinkDark_hex)
val brownLight = opaqueRgb(brownLight_hex)
val brownDark = opaqueRgb(brownDark_hex)
val grayLight = Color(grayLight_hex)
val grayDark = Color(grayDark_hex)
val gray2Light = Color(gray2Light_hex)
val gray2Dark = Color(gray2Dark_hex)
val gray3Light = Color(gray3Light_hex)
val gray3Dark = Color(gray3Dark_hex)
val gray4Light = Color(gray4Light_hex)
val gray4Dark = Color(gray4Dark_hex)
val gray5Light = Color(gray5Light_hex)
val gray5Dark = Color(gray5Dark_hex)
val gray6Light = Color(gray6Light_hex)
val gray6Dark = Color(gray6Dark_hex)

val shadowColor = gray4Dark
val cardColor = gray6Light
internal val hoverBackgroundColor = gray5Light
internal val uncheckedControlColor = gray4Light

// 功能色与系统原色独立，避免文字、图标和装饰线被一起替换。
val controlOutline = Color(0xFF818188)
val controlAccent = Color(0xFF0063C5)
val errorLabel = Color(0xFFBE2531)
