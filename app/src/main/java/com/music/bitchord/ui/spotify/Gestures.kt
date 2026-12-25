package com.music.bitchord.ui.spotify

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Artwork follows the finger sideways. Past a quarter of its width it skips,
 * otherwise it springs back. Double tap runs [onDoubleTap].
 */
internal fun Modifier.trackGestures(
    key: Any?,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onDoubleTap: () -> Unit,
): Modifier = composed {
    val offset = remember(key) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val next by rememberUpdatedState(onNext)
    val previous by rememberUpdatedState(onPrevious)
    val doubleTap by rememberUpdatedState(onDoubleTap)

    fun settle() {
        scope.launch { offset.animateTo(0f, spring(Spring.DampingRatioMediumBouncy)) }
    }

    pointerInput(key) {
        detectHorizontalDragGestures(
            onDragEnd = {
                val threshold = size.width / 4f
                if (abs(offset.value) > threshold) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (offset.value < 0f) next() else previous()
                }
                settle()
            },
            onDragCancel = { settle() },
            onHorizontalDrag = { change, delta ->
                change.consume()
                scope.launch { offset.snapTo(offset.value + delta) }
            },
        )
    }.pointerInput(key) {
        detectTapGestures(onDoubleTap = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            doubleTap()
        })
    }.graphicsLayer {
        translationX = offset.value
        rotationZ = offset.value / 80f
        alpha = 1f - (abs(offset.value) / (size.width * 2f)).coerceIn(0f, 0.5f)
    }
}

/** Pulsing placeholder rows shown while a list loads. */
@Composable
internal fun LoadingSkeleton(rows: Int = 6) {
    val pulse by rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 0.05f,
        targetValue = 0.14f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    val block = Color.White.copy(alpha = pulse)
    val shape = RoundedCornerShape(6.dp)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        repeat(rows) {
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).clip(shape).background(block))
                Column(Modifier.padding(start = 12.dp)) {
                    Box(Modifier.width(180.dp).height(14.dp).clip(shape).background(block))
                    Box(Modifier.padding(top = 8.dp).width(110.dp).height(12.dp).clip(shape).background(block))
                }
            }
        }
    }
}
