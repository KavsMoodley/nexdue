package com.example.nexdue.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nexdue.ui.components.EmptyState
import com.example.nexdue.ui.components.SwipeableTaskCard
import com.example.nexdue.ui.components.TaskFormDialog
import com.example.nexdue.ui.theme.rememberReduceMotion
import com.example.nexdue.ui.theme.rememberTagStyle
import com.example.nexdue.viewmodel.SortMode
import com.example.nexdue.viewmodel.TaskUi
import com.example.nexdue.viewmodel.TaskViewModel
import com.example.nexdue.viewmodel.TaskViewModel.Tab
import com.example.nexdue.viewmodel.UiEvent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(viewModel: TaskViewModel, modifier: Modifier = Modifier) {
    val activeTasks by viewModel.activeTasks.collectAsStateWithLifecycle()
    val chips by viewModel.chipTags.collectAsStateWithLifecycle()
    val selectedTag by viewModel.selectedTag.collectAsStateWithLifecycle()
    val tab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val sortMode by viewModel.sortMode.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val reduceMotion = rememberReduceMotion()

    var showForm by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskUi?>(null) }
    var confirmDelete by remember { mutableStateOf<TaskUi?>(null) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.MarkedComplete -> {
                    val result = snackbarHostState.showSnackbar(
                        "Marked complete",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoComplete(event.taskUi)
                    }
                }
                is UiEvent.Deleted -> {
                    val result = snackbarHostState.showSnackbar(
                        "Task deleted",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDelete()
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                        title = {
                            Column {
                                Text("Nexdue", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = buildString {
                                        append("${summary.active} active")
                                        if (summary.overdue > 0) append(" · ${summary.overdue} overdue")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        actions = {
                            Box {
                                IconButton(onClick = { sortMenuOpen = true }) {
                                    Icon(Icons.Default.Sort, contentDescription = "Sort tasks")
                                }
                                DropdownMenu(
                                    expanded = sortMenuOpen,
                                    onDismissRequest = { sortMenuOpen = false }
                                ) {
                                    SortMode.entries.forEach { mode ->
                                        DropdownMenuItem(
                                            text = { Text(mode.label) },
                                            trailingIcon = {
                                                if (sortMode == mode) {
                                                    Icon(Icons.Default.Check, contentDescription = null)
                                                }
                                            },
                                            onClick = {
                                                viewModel.setSortMode(mode)
                                                sortMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    )
                    TagFilterRow(
                        chips = chips,
                        selectedTag = selectedTag,
                        onSelect = viewModel::setFilter,
                        onClear = { viewModel.setFilter(null) },
                        reduceMotion = reduceMotion
                    )
                }
            },
            floatingActionButton = {
                FabAdd(
                    onClick = {
                        editingTask = null
                        showForm = true
                    },
                    reduceMotion = reduceMotion
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    SegmentedButton(
                        selected = tab == Tab.ACTIVE,
                        onClick = { viewModel.setTab(Tab.ACTIVE) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) { Text("Active") }
                    SegmentedButton(
                        selected = tab == Tab.COMPLETED,
                        onClick = { viewModel.setTab(Tab.COMPLETED) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) { Text("Completed") }
                }

                val tasks = activeTasks
                if (tasks.isEmpty()) {
                    EmptyState(
                        tab = tab,
                        filtered = selectedTag != null,
                        onClearFilter = { viewModel.setFilter(null) }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        state = rememberLazyListState()
                    ) {
                        items(tasks, key = { it.id }) { task ->
                            SwipeableTaskCard(
                                task = task,
                                onToggleComplete = viewModel::toggleCompleted,
                                onEdit = { editingTask = it; showForm = true },
                                onDelete = { confirmDelete = it },
                                onSwipeDelete = viewModel::delete,
                                modifier = Modifier.animateItem(
                                    fadeInSpec = if (reduceMotion) snap() else tween(220),
                                    placementSpec = spring(
                                        dampingRatio = 0.8f,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    fadeOutSpec = if (reduceMotion) snap() else tween(200)
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        TaskFormDialog(
            existing = editingTask,
            suggestedTags = chips.map { it.first },
            onSave = { id, title, tag, notes, date, time ->
                viewModel.saveTask(id, title, tag, notes, date, time)
            },
            onDismiss = { showForm = false }
        )
    }

    confirmDelete?.let { task ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete task?") },
            text = { Text("\"${task.title}\" will be permanently removed.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    viewModel.delete(task)
                    confirmDelete = null
                }) { Text("Delete") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { confirmDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FabAdd(onClick: () -> Unit, reduceMotion: Boolean) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = if (reduceMotion) snap() else
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "fabScale"
    )
    FloatingActionButton(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    ) {
        Icon(Icons.Default.Add, contentDescription = "Add task")
    }
}

@Composable
private fun TagFilterRow(
    chips: List<Pair<String, Int>>,
    selectedTag: String?,
    onSelect: (String) -> Unit,
    onClear: () -> Unit,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    if (chips.isEmpty()) return
    val isDark = isSystemInDarkTheme()
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        LazyRow(
            state = rememberLazyListState(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(chips, key = { it.first }) { (tag, count) ->
                val style = rememberTagStyle(tag)
                val accent = style.accent(isDark)
                FilterChip(
                    selected = tag == selectedTag,
                    onClick = { onSelect(if (tag == selectedTag) "" else tag) },
                    label = { Text("$tag ($count)") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.Transparent,
                        selectedContainerColor = style.container(isDark),
                        labelColor = accent,
                        selectedLabelColor = accent
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = tag == selectedTag,
                        borderColor = accent.copy(alpha = 0.45f),
                        selectedBorderColor = accent
                    ),
                    modifier = chipScaleModifier(selected = tag == selectedTag, reduceMotion = reduceMotion)
                )
            }
        }
        if (selectedTag != null) {
            IconButton(onClick = onClear) {
                Icon(Icons.Default.Close, contentDescription = "Clear filter")
            }
        }
    }
}

/** Quick spring pulse when a chip becomes selected. */
@Composable
private fun chipScaleModifier(selected: Boolean, reduceMotion: Boolean): Modifier {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected && !reduceMotion) {
            scale.animateTo(0.93f, tween(100))
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }
    return Modifier.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}