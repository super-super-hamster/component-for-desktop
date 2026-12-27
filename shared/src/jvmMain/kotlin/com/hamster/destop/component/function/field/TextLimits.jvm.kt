package com.hamster.destop.component.function.field

import java.util.regex.Pattern

// JVM 的扩展字素簇包含组合音标、肤色修饰符和 ZWJ 连接的 emoji。
private val grapheme = Pattern.compile("\\X")

internal actual fun splitCharacters(text: String): List<String> = buildList {
    val matcher = grapheme.matcher(text)
    while (matcher.find()) add(matcher.group())
}

internal actual fun characterCount(text: String): Int {
    val matcher = grapheme.matcher(text)
    var count = 0
    while (matcher.find()) count++
    return count
}
