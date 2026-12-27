package com.hamster.destop.component.function.interaction

internal actual val isMacDesktop = System.getProperty("os.name").startsWith("Mac", ignoreCase = true)
