package com.shine.auxi.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * Keeps foreground content at the full available width while leaving the screen
 * background full bleed. Always draw the background as a sibling before content.
 */
@Composable
fun AdaptivePageContent(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopCenter,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier.fillMaxSize(), contentAlignment = contentAlignment, content = content)
}
