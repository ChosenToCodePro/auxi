package com.shine.auxi.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect

/** Routes a guide request to each editable entity's own in-place guide animation. */
internal class EntityGuideRegistry {
    private data class Node(
        val canScroll: Boolean,
        val playGuide: () -> Unit
    )

    private val nodes = mutableStateMapOf<Any, Node>()

    fun report(key: Any, canScroll: Boolean, playGuide: () -> Unit) {
        nodes[key] = Node(canScroll, playGuide)
    }

    fun remove(key: Any) {
        nodes.remove(key)
    }

    fun request(key: Any) {
        val source = nodes[key] ?: return
        if (source.canScroll) return
        requestGuides()
    }

    fun requestGuides() {
        nodes.entries
            .filter { (_, node) -> node.canScroll }
            .forEach { (_, node) -> node.playGuide() }
    }
}

internal val LocalEntityGuideRegistry = staticCompositionLocalOf<EntityGuideRegistry?> { null }
internal val LocalPagerSwipeEntityBoundsChanged = staticCompositionLocalOf<(Any, Rect?) -> Unit> {
    { _, _ -> }
}

@Composable
internal fun EntityGuideHost(content: @Composable () -> Unit) {
    val registry = androidx.compose.runtime.remember { EntityGuideRegistry() }
    CompositionLocalProvider(LocalEntityGuideRegistry provides registry) {
        content()
    }
}
