package com.hamster.destop.component.function.field

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember

/** 键盘导航和惰性列表共用展示顺序。标题附在组内首项前，不单独占用索引。 */
internal class SearchResults<T : Any>(
    source: List<T>,
    group: ((T) -> String?)?
) {
    val items: List<T>
    val groupStarts: Map<Int, String?>

    init {
        if (group == null) {
            items = source
            groupStarts = emptyMap()
        } else {
            val groups = source.groupBy { group(it)?.takeUnless(String::isBlank) }
            val starts = mutableMapOf<Int, String?>()
            items = buildList(source.size) {
                for ((title, members) in groups) {
                    starts[size] = title
                    addAll(members)
                }
            }
            groupStarts = starts
        }
    }
}

@Composable
internal fun <T : Any> rememberSearchResults(
    items: List<T>,
    group: ((T) -> String?)?
): SearchResults<T> {
    val results by remember(items, group) {
        derivedStateOf { SearchResults(items, group) }
    }
    return results
}
