package com.hamster.destop.component.function.interaction

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.ui.input.pointer.PointerIcon
import java.awt.Cursor

internal actual fun resizeCursor(orientation: Orientation): PointerIcon {
    val cursor = when (orientation) {
        Orientation.Horizontal -> Cursor.E_RESIZE_CURSOR
        Orientation.Vertical -> Cursor.S_RESIZE_CURSOR
    }
    return PointerIcon(Cursor.getPredefinedCursor(cursor))
}
