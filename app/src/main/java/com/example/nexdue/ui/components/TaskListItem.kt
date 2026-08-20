package com.example.nexdue.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.nexdue.domain.Priority
import com.example.nexdue.domain.PriorityColors
import com.example.nexdue.ui.theme.rememberTagStyle
import com.example.nexdue.viewmodel.TaskUi

/**
 * Task card layout:
 * - [title] (strong) / [tag pill + due date] (secondary) / [notes] / [meter row]
 * - Priority bar and its label pill sit on one row so they read as one unit.
 * - Overdue cards get a red-tinted container (deliberate urgency, no borders);
 *   completed cards flatten and dim so they recede.
 * - The whole card is clickable (opens edit); checkbox and menu still work.
 */
@Composable
fun TaskListItem(
    task: TaskUi,
    onToggleComplete: (TaskUi) -> Unit,
    onEdit: (TaskUi) -> Unit,
    onDelete: (TaskUi) -> Unit,
    modifier: Modifier = Modifier
) {
    var menuOpen by remember { mutableStateOf(false) }
    val isDark = isSystemInDarkTheme()
    val tagStyle = rememberTagStyle(task.tag)
    val tagAccent = tagStyle.accent(isDark)
    val overdue = !task.completed && task.priority == Priority.OVERDUE
    val meterColor =
        if (task.completed) PriorityColors.done else PriorityColors.forPriority(task.priority)

    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    val container = when {
        task.completed -> lerp(surface, MaterialTheme.colorScheme.onSurfaceVariant, 0.08f)
        overdue -> lerp(surface, MaterialTheme.colorScheme.errorContainer, 0.30f)
        else -> surface
    }

    Card(
        onClick = { onEdit(task) },
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        elevation = CardDefaults.cardElevation(
            defaultElevation = when {
                task.completed -> 0.dp
                overdue -> 2.dp
                else -> 1.dp
            }
        )
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Checkbox(
                checked = task.completed,
                onCheckedChange = { onToggleComplete(task) },
                modifier = Modifier.padding(top = 12.dp)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 12.dp, bottom = 12.dp, end = 4.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                    color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TagPill(tag = task.tag, accent = tagAccent, completed = task.completed)
                    Text(
                        text = "Due ${task.dueLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (task.notes.isNotBlank()) {
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PriorityMeter(
                        fill = task.meterFill,
                        color = meterColor,
                        modifier = Modifier.weight(1f)
                    )
                    PriorityPill(
                        label = if (task.completed) "Done" else task.priority.label,
                        color = meterColor,
                        warning = overdue
                    )
                }
            }
            Box {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "Task actions",
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onEdit(task)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onDelete(task)
                        }
                    )
                }
            }
        }
    }
}

/** Small rounded container for the tag label, tinted with the tag color. */
@Composable
private fun TagPill(tag: String, accent: Color, completed: Boolean) {
    val container = if (completed) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)
    } else {
        accent.copy(alpha = 0.16f)
    }
    val textColor = if (completed) MaterialTheme.colorScheme.onSurfaceVariant else accent
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(container)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = tag,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1
        )
    }
}

/**
 * Priority label pill, tinted with the meter color so it reads as part of the
 * progress bar. Overdue pills carry a warning glyph.
 */
@Composable
private fun PriorityPill(label: String, color: Color, warning: Boolean) {
    val isDark = isSystemInDarkTheme()
    val container = color.copy(alpha = if (isDark) 0.22f else 0.12f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(container)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        if (warning) {
            Icon(
                Icons.Default.Warning,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(12.dp).padding(end = 2.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1
        )
    }
}