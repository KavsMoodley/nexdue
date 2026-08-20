package com.example.nexdue.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.nexdue.viewmodel.TaskUi
import kotlin.math.roundToInt

private enum class DragValue { COMPLETE, IDLE, DELETE }

/**
 * Wraps a [TaskListItem] with swipe gestures:
 * - swipe right  -> complete the task (green check reveal)
 * - swipe left   -> delete it immediately (red trash reveal; Undo snackbar)
 * The card springs back after the action fires.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeableTaskCard(
    task: TaskUi,
    onToggleComplete: (TaskUi) -> Unit,
    onEdit: (TaskUi) -> Unit,
    onDelete: (TaskUi) -> Unit,
    onSwipeDelete: (TaskUi) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val state = remember {
        AnchoredDraggableState(
            initialValue = DragValue.IDLE,
            anchors = DraggableAnchors { DragValue.IDLE at 0f },
            positionalThreshold = { it * 0.35f },
            velocityThreshold = { with(density) { 500.dp.toPx() } },
            snapAnimationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            decayAnimationSpec = exponentialDecay()
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { size ->
                state.updateAnchors(
                    DraggableAnchors {
                        DragValue.COMPLETE at size.width.toFloat()
                        DragValue.IDLE at 0f
                        DragValue.DELETE at -size.width.toFloat()
                    }
                )
            }
    ) {
        // Green reveal (complete) on the left, red reveal (delete) on the right.
        // Clipped to the card shape so they never peek out around the corners.
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF16A34A))
        ) {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 28.dp)
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFDC2626))
        ) {
            Icon(
                Icons.Default.Delete,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 28.dp)
            )
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(state.requireOffset().roundToInt(), 0) }
                .anchoredDraggable(state, Orientation.Horizontal)
        ) {
            TaskListItem(
                task = task,
                onToggleComplete = onToggleComplete,
                onEdit = onEdit,
                onDelete = onDelete
            )
        }
    }

    LaunchedEffect(state.currentValue, task.id) {
        when (state.currentValue) {
            DragValue.COMPLETE -> {
                if (!task.completed) onToggleComplete(task)
                state.snapTo(DragValue.IDLE)
            }
            DragValue.DELETE -> {
                onSwipeDelete(task)
                state.snapTo(DragValue.IDLE)
            }
            DragValue.IDLE -> Unit
        }
    }
}