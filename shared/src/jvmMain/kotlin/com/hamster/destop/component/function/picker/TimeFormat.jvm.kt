package com.hamster.destop.component.function.picker

import java.text.DateFormat
import java.text.SimpleDateFormat

internal actual fun systemUses12Hours(): Boolean {
    val pattern = (DateFormat.getTimeInstance(DateFormat.SHORT) as? SimpleDateFormat)?.toPattern()
    return pattern?.any { it == 'h' || it == 'K' } == true
}
