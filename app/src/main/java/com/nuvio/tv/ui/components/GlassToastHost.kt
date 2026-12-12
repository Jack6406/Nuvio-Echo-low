@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GlassToastMessage(
    val id: Long = System.nanoTime(),
    val text: String,
    val durationMs: Long = 2800L
)

/**
 * Lightweight app-wide bus for frosted-glass in-app toasts.
 * Replaces legacy grey Android system Toast bubbles with a non-focusable glass pill.
 */
object GlassToastBus {
    private val _current = MutableStateFlow<GlassToastMessage?>(null)
    val current: StateFlow<GlassToastMessage?> = _current.asStateFlow()

    fun show(text: String, durationMs: Long = 2800L) {
        if (text.isBlank()) return
        _current.value = GlassToastMessage(text = text, durationMs = durationMs)
    }

    fun dismiss(id: Long) {
        if (_current.value?.id == id) {
            _current.value = null
        }
    }
}

@Composable
fun GlassToastHost(modifier: Modifier = Modifier) {
    val toast by GlassToastBus.current.collectAsState()

    LaunchedEffect(toast?.id) {
        val active = toast ?: return@LaunchedEffect
        delay(active.durationMs)
        GlassToastBus.dismiss(active.id)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 44.dp, start = 48.dp, end = 48.dp)
            .zIndex(99f),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = toast != null,
            enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 3 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { it / 3 }
        ) {
            val shape = RoundedCornerShape(999.dp)
            val message = toast?.text.orEmpty()
            Box(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .clip(shape)
                    .background(Color.Black.copy(alpha = 0.28f))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.22f),
                                Color.White.copy(alpha = 0.14f),
                                Color.White.copy(alpha = 0.18f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.14f),
                                Color.White.copy(alpha = 0.26f)
                            )
                        ),
                        shape = shape
                    )
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = message,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
