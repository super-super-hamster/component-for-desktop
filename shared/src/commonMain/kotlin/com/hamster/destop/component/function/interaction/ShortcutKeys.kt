package com.hamster.destop.component.function.interaction

import androidx.compose.ui.input.key.*

// 使用固定的按键名称，避免系统语言和 Ctrl 组合键产生的控制字符改变保存的值。
private val shortcutKeys = buildMap {
    listOf(
        Key.A, Key.B, Key.C, Key.D, Key.E, Key.F, Key.G, Key.H, Key.I, Key.J, Key.K, Key.L, Key.M,
        Key.N, Key.O, Key.P, Key.Q, Key.R, Key.S, Key.T, Key.U, Key.V, Key.W, Key.X, Key.Y, Key.Z
    ).forEachIndexed { i, key -> put(key, ('A' + i).toString()) }
    listOf(
        Key.Zero, Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine
    ).forEachIndexed { i, key -> put(key, i.toString()) }
    listOf(
        Key.NumPad0, Key.NumPad1, Key.NumPad2, Key.NumPad3, Key.NumPad4,
        Key.NumPad5, Key.NumPad6, Key.NumPad7, Key.NumPad8, Key.NumPad9
    ).forEachIndexed { i, key -> put(key, "Num$i") }
    listOf(
        Key.F1, Key.F2, Key.F3, Key.F4, Key.F5, Key.F6, Key.F7, Key.F8, Key.F9, Key.F10, Key.F11, Key.F12
    ).forEachIndexed { i, key -> put(key, "F${i + 1}") }
    putAll(mapOf(
        Key.Spacebar to "Space", Key.Tab to "Tab", Key.Enter to "Enter", Key.NumPadEnter to "NumEnter",
        Key.Backspace to "Backspace", Key.Delete to "Delete", Key.Insert to "Insert",
        Key.MoveHome to "Home", Key.MoveEnd to "End", Key.PageUp to "PageUp", Key.PageDown to "PageDown",
        Key.DirectionLeft to "Left", Key.DirectionRight to "Right",
        Key.DirectionUp to "Up", Key.DirectionDown to "Down",
        Key.Plus to "+", Key.Minus to "-", Key.Equals to "=", Key.Grave to "`",
        Key.LeftBracket to "[", Key.RightBracket to "]", Key.Backslash to "\\", Key.Slash to "/",
        Key.Semicolon to ";", Key.Apostrophe to "'", Key.Comma to ",", Key.Period to ".",
        Key.NumPadAdd to "+", Key.NumPadSubtract to "-", Key.NumPadDivide to "Num/",
        Key.NumPadMultiply to "Num*", Key.NumPadDot to "Num."
    ))
}

internal val Key.isShortcutModifier: Boolean
    get() = when (this) {
        Key.CtrlLeft, Key.CtrlRight, Key.AltLeft, Key.AltRight,
        Key.ShiftLeft, Key.ShiftRight, Key.MetaLeft, Key.MetaRight -> true
        else -> false
    }

/** 单独按下修饰键只更新预览。未识别的物理按键不写入快捷键。 */
internal fun KeyEvent.shortcutLabel(): String? {
    val main = if (key.isShortcutModifier) null else shortcutKeys[key] ?: return null
    return buildList {
        if (isCtrlPressed) add("Ctrl")
        if (isAltPressed) add("Alt")
        if (isShiftPressed) add("Shift")
        if (isMetaPressed) add("Meta")
        if (main != null) add(main)
    }.joinToString("+")
}

internal expect val isMacDesktop: Boolean

/** 只改变键帽，不修改保存值。Control 和 Command 对应不同物理键。 */
internal fun platformShortcutLabel(key: String, mac: Boolean = isMacDesktop): String =
    if (!mac) key else when (key) {
        "Meta" -> "⌘"
        "Ctrl" -> "⌃"
        "Shift" -> "⇧"
        "Alt" -> "⌥"
        else -> key
    }
