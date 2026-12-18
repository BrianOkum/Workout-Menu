package com.workoutbuilder.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.workoutbuilder.app.AppViewModel
import com.workoutbuilder.app.BuildMode
import com.workoutbuilder.app.Picker
import com.workoutbuilder.app.data.AppData
import com.workoutbuilder.app.data.Category
import com.workoutbuilder.app.data.Exercise
import com.workoutbuilder.app.data.ExerciseInfo
import com.workoutbuilder.app.data.Gym
import com.workoutbuilder.app.data.Workout
import com.workoutbuilder.app.data.exerciseIndex

/**
 * The build page. The Build tab shows it as Quick create (Sync sends to the watch);
 * Workouts › New shows it as Save new, and Edit on a saved workout as Edit workout.
 */
@Composable
fun BuildScreen(vm: AppViewModel, mode: BuildMode) {
    val data = vm.data
    val index = remember(data) { data.exerciseIndex() }
    val picker = vm.picker(mode)
    val sel = picker.ids.filter { index.containsKey(it) }
    // Catalog editing (reorder, rename, recolor) lives on Quick create only.
    val catalogEdit = mode == BuildMode.QUICK && vm.editMode
    // Catalog editing always shows everything; otherwise the chosen gym (if any) filters it.
    val gym = if (catalogEdit) null else data.activeGym()
    val shown: List<Pair<Category, List<Exercise>>> = if (gym == null) {
        data.categories.map { it to it.exercises }
    } else {
        data.categories.mapNotNull { c ->
            val ex = c.exercises.filter { it.id in gym.exerciseIds }
            if (ex.isEmpty()) null else c to ex
        }
    }
    val editingName = vm.editingWorkout()?.name

    Column(Modifier.fillMaxSize()) {
        if (mode != BuildMode.QUICK) {
            BackRow("Workouts", onBack = vm::closeComposer)
        }
        ScreenHeader(
            title = when (mode) {
                BuildMode.QUICK -> "Quick create"
                BuildMode.NEW -> "Save new"
                BuildMode.EDIT -> "Edit workout"
            },
            subtitle = when {
                catalogEdit -> "Hold and drag to reorder. Tap to rename."
                mode == BuildMode.QUICK -> "Pick exercises, then Sync to send them to your watch."
                mode == BuildMode.NEW -> "Pick exercises, then Save and name it."
                else -> "Changing “${editingName ?: "workout"}”."
            },
            action = if (mode != BuildMode.QUICK) null else quickActions(vm),
        )
        if (data.gyms.isNotEmpty() && !catalogEdit) {
            GymChips(vm)
        }
        BuildList(vm, mode, data, shown, sel, picker, catalogEdit, gym)
        if (!catalogEdit && (sel.isNotEmpty() || mode == BuildMode.EDIT)) {
            SelectionSheet(vm, mode, picker, sel, index)
        }
    }
}

/** Settings and Edit buttons, shown on Quick create only. */
private fun quickActions(vm: AppViewModel): @Composable () -> Unit = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!vm.editMode) {
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(C.Surface2)
                                    .border(1.dp, C.ButtonBorder, CircleShape)
                                    .clickable(role = Role.Button, onClickLabel = "Settings", onClick = vm::openSettings)
                                    .semantics { contentDescription = "Settings" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(AppIcons.Settings, contentDescription = null, tint = C.Text, modifier = Modifier.size(20.dp))
                            }
                        }
                        PillButton(if (vm.editMode) "Done" else "Edit", onClick = vm::toggleEditMode)
                    }
}

@Composable
private fun ColumnScope.BuildList(
    vm: AppViewModel,
    mode: BuildMode,
    data: AppData,
    shown: List<Pair<Category, List<Exercise>>>,
    sel: List<String>,
    picker: Picker,
    catalogEdit: Boolean,
    gym: Gym?,
) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(shown, key = { _, p -> p.first.id }) { _, (cat, exercises) ->
                CategorySection(vm, cat, data.categories.indexOf(cat), sel, exercises, picker, catalogEdit, filtered = gym != null)
            }
            if (gym != null && shown.isEmpty()) {
                item(key = "empty-gym") {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("${gym.name} has no exercises yet.", fontSize = 15.sp, color = C.Muted)
                        PillButton("Set up ${gym.name}", onClick = { vm.openGym(gym.id) })
                    }
                }
            }
            if (gym == null && mode == BuildMode.QUICK) item(key = "new-category") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .dashedBorder(C.Border2, 20.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(role = Role.Button, onClick = vm::addCategory),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(AppIcons.Plus, contentDescription = null, tint = C.Muted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("New category", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = C.Muted)
                }
            }
        }
}

/** "All" plus one chip per gym. Only shown once at least one gym exists. */
@Composable
private fun GymChips(vm: AppViewModel) {
    val active = vm.data.activeGymId
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GymChip("All", active == null) { vm.setActiveGym(null) }
        vm.data.gyms.forEach { g ->
            GymChip(g.name.ifBlank { "Untitled gym" }, g.id == active) { vm.setActiveGym(g.id) }
        }
    }
}

@Composable
private fun GymChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .height(36.dp)
            .clip(Pill)
            .background(if (selected) C.Text else Color.Transparent)
            .border(1.dp, if (selected) C.Text else C.Border2, Pill)
            .toggleable(value = selected, role = Role.RadioButton, onValueChange = { onClick() })
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (selected) C.Bg else C.Text2)
    }
}

@Composable
private fun CategorySection(
    vm: AppViewModel,
    cat: Category,
    position: Int,
    sel: List<String>,
    exercises: List<Exercise>,
    picker: Picker,
    catalogEdit: Boolean,
    filtered: Boolean,
) {
    val color = Color(cat.color)
    val collapsed = !catalogEdit && cat.id in vm.data.collapsed
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(color.copy(alpha = 0.08f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (catalogEdit) {
            CategoryEditHeader(vm, cat, position)
        } else {
            val picked = cat.exercises.count { it.id in sel }
            val rotation by animateFloatAsState(if (collapsed) -90f else 0f, label = "chevron")
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClickLabel = if (collapsed) "Expand" else "Collapse") { vm.toggleCollapsed(cat.id) }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    cat.name.uppercase(),
                    color = color,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.04.em,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (picked > 0) {
                    Text("$picked picked", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.Muted)
                }
                Icon(
                    AppIcons.ChevronDown,
                    contentDescription = null,
                    tint = C.Muted,
                    modifier = Modifier.padding(start = 8.dp).size(20.dp).rotate(rotation),
                )
            }
        }
        AnimatedVisibility(
            visible = !collapsed,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            if (catalogEdit) EditableBubbles(vm, cat) else SelectableBubbles(vm, cat, sel, exercises, picker, filtered)
        }
    }
}

@Composable
private fun CategoryEditHeader(vm: AppViewModel, cat: Category, position: Int) {
    val color = Color(cat.color)
    val count = vm.data.categories.size
    Row(
        Modifier.padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SquareIconButton(onClick = { vm.recolorCategory(cat.id) }, contentDescription = "Change category color") {
            Box(Modifier.size(20.dp).clip(CircleShape).background(color))
        }
        InputField(
            value = cat.name,
            onValueChange = { vm.renameCategory(cat.id, it) },
            modifier = Modifier.weight(1f).height(44.dp),
            textStyle = TextStyle(fontFamily = OpenSans, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = color),
            radius = 12.dp,
            background = C.Sheet,
        )
        SquareIconButton(onClick = { vm.moveCategory(position, -1) }, contentDescription = "Move category up", enabled = position > 0) {
            Icon(AppIcons.ChevronUp, contentDescription = null, tint = if (position > 0) C.Text else C.Border2, modifier = Modifier.size(20.dp))
        }
        SquareIconButton(onClick = { vm.moveCategory(position, 1) }, contentDescription = "Move category down", enabled = position < count - 1) {
            Icon(AppIcons.ChevronDown, contentDescription = null, tint = if (position < count - 1) C.Text else C.Border2, modifier = Modifier.size(20.dp))
        }
        SquareIconButton(onClick = { vm.deleteCategory(cat.id) }, contentDescription = "Delete category") {
            Icon(AppIcons.Close, contentDescription = null, tint = C.Muted, modifier = Modifier.size(18.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectableBubbles(
    vm: AppViewModel,
    cat: Category,
    sel: List<String>,
    exercises: List<Exercise>,
    picker: Picker,
    filtered: Boolean,
) {
    val color = Color(cat.color)
    FlowRow(
        Modifier.fillMaxWidth().padding(bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        exercises.forEach { ex ->
            key(ex.id) {
                SelectBubble(ex.name, ex.id in sel, color) { picker.toggle(ex.id) }
            }
        }
        AddBubble(color) { vm.openAddExercise(cat.id, filtered) }
    }
}

/** An exercise "bubble" that highlights when on. Also used by the gym editor. */
@Composable
internal fun SelectBubble(text: String, on: Boolean, color: Color, onToggle: () -> Unit) {
    Box(
        Modifier
            .heightIn(min = 44.dp)
            .clip(Pill)
            .background(if (on) color else color.copy(alpha = 0.14f))
            .border(1.dp, if (on) color else color.copy(alpha = 0.35f), Pill)
            .toggleable(value = on, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            fontSize = 15.sp,
            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
            color = if (on) C.Bg else C.Text,
        )
    }
}

@Composable
private fun AddBubble(color: Color, onClick: () -> Unit) {
    Row(
        Modifier
            .heightIn(min = 44.dp)
            .dashedBorder(color.copy(alpha = 0.55f), 999.dp)
            .clip(Pill)
            .clickable(role = Role.Button, onClickLabel = "Add exercise", onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(AppIcons.Plus, contentDescription = null, tint = C.Muted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Add", fontSize = 14.sp, color = C.Muted)
    }
}

/**
 * Edit mode: hold a bubble and drag it to a new spot within its category; tap to rename/move/delete.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditableBubbles(vm: AppViewModel, cat: Category) {
    val color = Color(cat.color)
    val bounds = remember { mutableStateMapOf<String, Rect>() }
    var dragId by remember { mutableStateOf<String?>(null) }
    var pointer by remember { mutableStateOf(Offset.Zero) }
    var grab by remember { mutableStateOf(Offset.Zero) }
    var lastSwap by remember { mutableStateOf<String?>(null) }
    val currentCat by rememberUpdatedState(cat)

    FlowRow(
        Modifier.fillMaxWidth().padding(bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        cat.exercises.forEach { ex ->
            key(ex.id) {
                val isDragging = dragId == ex.id
                Box(
                    Modifier
                        .zIndex(if (isDragging) 1f else 0f)
                        .onGloballyPositioned { bounds[ex.id] = it.boundsInRoot() }
                        .pointerInput(ex.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { local ->
                                    val b = bounds[ex.id]
                                    if (b != null) {
                                        dragId = ex.id
                                        grab = local
                                        pointer = Offset(b.left + local.x, b.top + local.y)
                                        lastSwap = null
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val b = bounds[ex.id] ?: return@detectDragGesturesAfterLongPress
                                    pointer = Offset(b.left + change.position.x, b.top + change.position.y)
                                    val swap = lastSwap
                                    if (swap != null && bounds[swap]?.contains(pointer) != true) lastSwap = null
                                    val target = currentCat.exercises.indexOfFirst { e ->
                                        e.id != ex.id && e.id != lastSwap && bounds[e.id]?.contains(pointer) == true
                                    }
                                    if (target >= 0) {
                                        lastSwap = currentCat.exercises[target].id
                                        vm.moveExerciseTo(currentCat.id, ex.id, target)
                                    }
                                },
                                onDragEnd = { dragId = null },
                                onDragCancel = { dragId = null },
                            )
                        }
                        .graphicsLayer {
                            val b = bounds[ex.id]
                            if (isDragging && b != null) {
                                translationX = pointer.x - grab.x - b.left
                                translationY = pointer.y - grab.y - b.top
                                scaleX = 1.06f
                                scaleY = 1.06f
                                shadowElevation = 12.dp.toPx()
                                shape = Pill
                                clip = true
                            }
                        }
                        .heightIn(min = 44.dp)
                        .clip(Pill)
                        .background(if (isDragging) color.copy(alpha = 0.35f) else color.copy(alpha = 0.14f))
                        .border(1.dp, color.copy(alpha = if (isDragging) 0.9f else 0.35f), Pill)
                        .clickable(role = Role.Button, onClickLabel = "Edit exercise") { vm.openEditExercise(ex.id) }
                        .padding(start = 10.dp, end = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DragDots(C.Muted2, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(ex.name, fontSize = 15.sp, color = C.Text)
                    }
                }
            }
        }
        AddBubble(color) { vm.openAddExercise(cat.id, filtered = false) }
    }
}

/**
 * The bottom sheet holding the exercises picked so far. Drag the handle (or tap it) to expand or
 * collapse; hold the six-dot handle on a row and drag to reorder.
 */
@Composable
private fun SelectionSheet(vm: AppViewModel, mode: BuildMode, picker: Picker, sel: List<String>, index: Map<String, ExerciseInfo>) {
    val density = LocalDensity.current
    val collapsedH = 78.dp
    val expandedH = (collapsedH + 16.dp + 56.dp * sel.size).coerceAtMost(460.dp)
    var dragging by remember { mutableStateOf(false) }
    var dragH by remember { mutableStateOf(collapsedH) }
    val animH by animateDpAsState(if (picker.sheetOpen) expandedH else collapsedH, label = "sheet")
    val height = if (dragging) dragH else animH

    val dragState = rememberDraggableState { delta ->
        dragH = (dragH - with(density) { delta.toDp() }).coerceIn(collapsedH, expandedH)
    }
    val dragModifier = Modifier.draggable(
        state = dragState,
        orientation = Orientation.Vertical,
        onDragStarted = {
            dragH = height
            dragging = true
        },
        onDragStopped = { velocity ->
            picker.sheetOpen = when {
                velocity < -600f -> true
                velocity > 600f -> false
                else -> dragH > (collapsedH + expandedH) / 2
            }
            dragging = false
        },
    )
    val noRipple = remember { MutableInteractionSource() }
    val names = sel.mapNotNull { index[it]?.exercise?.name }

    Column(
        Modifier
            .fillMaxWidth()
            .height(height)
            .shadow(16.dp, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(C.Sheet),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(22.dp)
                .then(dragModifier)
                .clickable(interactionSource = noRipple, indication = null) { picker.sheetOpen = !picker.sheetOpen },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(width = 40.dp, height = 5.dp).clip(Pill).background(C.Handle))
        }
        Row(
            Modifier.fillMaxWidth().height(48.dp).padding(start = 16.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .then(dragModifier)
                    .clickable(interactionSource = noRipple, indication = null) { picker.sheetOpen = !picker.sheetOpen },
            ) {
                Text(
                    "${sel.size} ${if (sel.size == 1) "exercise" else "exercises"}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = C.Text,
                )
                Text(names.joinToString(", "), fontSize = 13.sp, color = C.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val arrow by animateFloatAsState(if (picker.sheetOpen) 180f else 0f, label = "arrow")
            SquareIconButton(
                onClick = { picker.sheetOpen = !picker.sheetOpen },
                contentDescription = if (picker.sheetOpen) "Collapse list" else "Expand list",
            ) {
                Icon(AppIcons.ChevronUp, contentDescription = null, tint = C.Text, modifier = Modifier.size(20.dp).rotate(arrow))
            }
            PrimaryButton(
                text = when (mode) {
                    BuildMode.QUICK -> "Sync"
                    BuildMode.NEW -> "Save"
                    BuildMode.EDIT -> "Update"
                },
                onClick = if (mode == BuildMode.QUICK) vm::syncQuick else vm::openSaveDialog,
                height = 44.dp,
                fontSize = 15.sp,
                radius = 12.dp,
            )
        }
        ReorderList(picker, index, Modifier.weight(1f))
    }
}

@Composable
private fun ReorderList(picker: Picker, index: Map<String, ExerciseInfo>, modifier: Modifier) {
    val density = LocalDensity.current
    val rowPx = with(density) { 56.dp.toPx() }
    val topPadPx = with(density) { 8.dp.toPx() }
    val gripPx = with(density) { (8.dp + 44.dp).toPx() }
    val scroll = rememberScrollState()
    var dragId by remember { mutableStateOf<String?>(null) }
    var dragDy by remember { mutableFloatStateOf(0f) }

    Column(
        modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val row = ((down.position.y + scroll.value - topPadPx) / rowPx).toInt()
                    if (down.position.x > gripPx || row !in picker.ids.indices) return@awaitEachGesture
                    down.consume()
                    val id = picker.ids[row]
                    dragId = id
                    dragDy = 0f
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        dragDy += change.position.y - change.previousPosition.y
                        change.consume()
                        var i = picker.ids.indexOf(id)
                        while (dragDy > rowPx / 2 && i in 0 until picker.ids.size - 1) {
                            picker.move(i, i + 1); i += 1; dragDy -= rowPx
                        }
                        while (dragDy < -rowPx / 2 && i > 0) {
                            picker.move(i, i - 1); i -= 1; dragDy += rowPx
                        }
                    }
                    dragId = null
                    dragDy = 0f
                }
            }
            .verticalScroll(scroll)
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        picker.ids.forEach { id ->
            key(id) {
                val info = index[id]
                if (info != null) {
                    val isDragging = dragId == id
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragDy else 0f
                                shadowElevation = if (isDragging) 16.dp.toPx() else 0f
                                shape = RoundedCornerShape(12.dp)
                                clip = true
                            }
                            .background(if (isDragging) C.RowDrag else C.Row),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(width = 44.dp, height = 52.dp)
                                .semantics { contentDescription = "Drag to reorder ${info.exercise.name}" },
                            contentAlignment = Alignment.Center,
                        ) {
                            DragDots(C.Muted2)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(info.exercise.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(info.category.name, fontSize = 12.sp, color = Color(info.category.color))
                        }
                        Box(
                            Modifier
                                .size(width = 44.dp, height = 52.dp)
                                .clickable(role = Role.Button, onClickLabel = "Remove") { picker.toggle(id) }
                                .semantics { contentDescription = "Remove ${info.exercise.name}" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(AppIcons.Close, contentDescription = null, tint = C.Muted2, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        if (picker.ids.isNotEmpty()) {
            Text(
                "Clear all",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = C.Muted,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button) { picker.clear() }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}
