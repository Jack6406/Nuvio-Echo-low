@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon

/**
 * Set of media IDs currently saved in the active profile's Library.
 * Provided at the root in MainActivity so Search & Discover poster cards can
 * display an In-Library bookmark indicator without changing ViewModel constructors.
 */
val LocalLibraryIds = staticCompositionLocalOf<Set<String>> { emptySet() }

/**
 * Enables the top-left In-Library bookmark badge on poster cards inside Search & Discover.
 */
val LocalShowLibraryBadge = staticCompositionLocalOf { false }

fun Set<String>.containsMediaId(id: String): Boolean {
    if (isEmpty() || id.isBlank()) return false
    if (id in this) return true
    val trimmed = id.substringBefore(':')
    return trimmed != id && trimmed in this
}

/**
 * Circular In-Library bookmark badge rendered at the top-left corner of Search & Discover posters.
 */
@Composable
fun InLibraryBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.56f))
            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Bookmark,
            contentDescription = "In Library",
            tint = Color.White.copy(alpha = 0.88f),
            modifier = Modifier.size(12.5.dp)
        )
    }
}
