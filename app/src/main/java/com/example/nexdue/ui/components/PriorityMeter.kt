package com.example.nexdue.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.nexdue.ui.theme.rememberReduceMotion

/**
 * Clean priority progress bar: rounded track with a gradient fill whose color
 * derives from the due date. The fill animates from 0 on first appearance and
 * whenever the fill changes (e.g. a task crossing from Medium into High).
 * Reduce-motion disables the animation.
 */
@Composable
fun PriorityMeter(
    fill: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val reduceMotion = rememberReduceMotion()
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }

    val animatedFill by animateFloatAsState(
        targetValue = if (started || reduceMotion) fill else 0f,
        animationSpec = if (reduceMotion) snap() else tween(500, easing = FastOutSlowInEasing),
        label = "priorityFill"
    )
    val animatedColor by animateColorAsState(
        targetValue = color,
        animationSpec = if (reduceMotion) snap() else tween(400, easing = FastOutSlowInEasing),
        label = "priorityColor"
    )
    // Deeper shade on the left "root" of the bar, fading to the base color.
    val deep = remember(color) { lerp(color, Color.Black, 0.22f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedFill)
                .fillMaxHeight()
                .background(Brush.horizontalGradient(listOf(deep, animatedColor)))
        )
    }
}