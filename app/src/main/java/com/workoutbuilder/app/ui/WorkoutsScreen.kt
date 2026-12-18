package com.workoutbuilder.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.workoutbuilder.app.AppViewModel
import com.workoutbuilder.app.data.ExerciseInfo
import com.workoutbuilder.app.data.Session
import com.workoutbuilder.app.data.Track
import com.workoutbuilder.app.data.Workout
import com.workoutbuilder.app.data.bestSet
import com.workoutbuilder.app.data.dayLabel
import com.workoutbuilder.app.data.exerciseIndex
import com.workoutbuilder.app.data.fmtTime
import com.workoutbuilder.app.data.fmtWeight
import com.workoutbuilder.app.data.setLabel
import com.workoutbuilder.app.data.statKind

@Composable
fun WorkoutsScreen(vm: AppViewModel) {
    val open = vm.data.workoutById(vm.openWorkoutId)
    if (open != null) WorkoutDetail(vm, open, isQuick = open.id == vm.data.quick?.id) else WorkoutList(vm)
}

@Composable
private fun WorkoutList(vm: AppViewModel) {
    val data = vm.data
    val index = remember(data) { data.exerciseIndex() }
    val today = vm.today()
    Column(Modifier.fillMaxSize()) {
        val n = data.workouts.size
        ScreenHeader(
            title = "Workouts",
            subtitle = "$n saved ${if (n == 1) "workout" else "workouts"}",
            action = {
                PillButton("New", icon = AppIcons.Plus, onClick = vm::startNewWorkout)
            },
        )
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Watch: ${vm.watch.status}",
                fontSize = 13.sp,
                color = C.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                "Sync now",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = C.Text2,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = vm::pushToWatch)
                    .padding(horizontal = 8.dp, vertical = 12.dp),
            )
        }
        if (data.workouts.isEmpty() && data.quick == null) {
            Text(
                "No workouts yet. Tap New to build and name one, or use Quick create on the Build tab.",
                fontSize = 15.sp,
                color = C.Muted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            data.quick?.let { q ->
                item(key = "quick") {
                    val ex = q.exerciseIds.mapNotNull { index[it] }
                    val doneToday = q.lastDoneEpochDay == today
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(C.Surface)
                            .dashedBorder(C.Border2, 18.dp)
                            .clickable(role = Role.Button) { vm.openWorkout(q.id) }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("QUICK WORKOUT · NOT SAVED", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.06.em, color = C.Muted)
                        Text(q.name, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = C.Text)
                        Text(
                            "${ex.size} ${if (ex.size == 1) "exercise" else "exercises"}" + if (doneToday) " · Done today" else "",
                            fontSize = 13.sp,
                            color = C.Muted,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ex.forEach { Box(Modifier.size(width = 22.dp, height = 6.dp).clip(Pill).background(Color(it.category.color))) }
                        }
                        Text(ex.joinToString(" · ") { it.exercise.name }, fontSize = 14.sp, color = C.Text2)
                    }
                }
            }
            items(data.workouts, key = { it.id }) { w ->
                val ex = w.exerciseIds.mapNotNull { index[it] }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(C.Surface)
                        .border(1.dp, C.Border, RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button) { vm.openWorkout(w.id) }
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(w.name, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = C.Text)
                    val last = w.lastDoneEpochDay?.let { "Last done " + dayLabel(it, today) } ?: "Not done yet"
                    Text("${ex.size} ${if (ex.size == 1) "exercise" else "exercises"} · $last", fontSize = 13.sp, color = C.Muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ex.forEach { Box(Modifier.size(width = 22.dp, height = 6.dp).clip(Pill).background(Color(it.category.color))) }
                    }
                    Text(ex.joinToString(" · ") { it.exercise.name }, fontSize = 14.sp, color = C.Text2)
                }
            }
        }
    }
}

@Composable
private fun WorkoutDetail(vm: AppViewModel, w: Workout, isQuick: Boolean) {
    val data = vm.data
    val index = remember(data) { data.exerciseIndex() }
    val ids = w.exerciseIds.filter { index.containsKey(it) }
    val nDone = ids.count { vm.done[it] == true }
    Column(Modifier.fillMaxSize()) {
        if (isQuick) {
            BackRow("Workouts", onBack = vm::closeWorkout)
        } else {
            BackRow("Workouts", onBack = vm::closeWorkout) {
                PillButton("Edit", onClick = { vm.editWorkout(w.id) }, height = 40.dp)
            }
        }
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isQuick) {
                Text("QUICK WORKOUT · NOT SAVED", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.06.em, color = C.Muted)
                Text(w.name, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = C.Text)
            } else {
                // Tap the name to rename the workout.
                Row(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button, onClickLabel = "Rename") { vm.openRename(w.id) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(w.name, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = C.Text, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(8.dp))
                    Icon(AppIcons.Pencil, contentDescription = "Rename", tint = C.Muted2, modifier = Modifier.size(18.dp))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val fraction = if (ids.isEmpty()) 0f else nDone.toFloat() / ids.size
                Box(Modifier.weight(1f).height(6.dp).clip(Pill).background(C.Track)) {
                    Box(Modifier.fillMaxWidth(fraction).height(6.dp).clip(Pill).background(C.Text))
                }
                Spacer(Modifier.width(10.dp))
                Text("$nDone of ${ids.size} done", fontSize = 13.sp, color = C.Muted)
            }
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(ids, key = { it }) { id -> ExerciseRow(vm, index.getValue(id)) }
            item(key = "finish") {
                if (isQuick) {
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryButton("Finish", onClick = { vm.finishWorkout(save = false) }, modifier = Modifier.weight(1f))
                        PrimaryButton("Finish & save", onClick = { vm.finishWorkout(save = true) }, modifier = Modifier.weight(1f))
                    }
                } else {
                    PrimaryButton("Finish workout", onClick = { vm.finishWorkout() }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                }
            }
            item(key = "delete") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        if (isQuick) "Discard quick workout" else "Delete workout",
                        fontSize = 14.sp,
                        color = C.Muted2,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { vm.deleteWorkout(w.id) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseRow(vm: AppViewModel, info: ExerciseInfo) {
    val id = info.exercise.id
    val color = Color(info.category.color)
    val isDone = vm.done[id] == true
    val sessions = vm.data.history[id].orEmpty()
    val today = vm.today()
    val last = sessions.lastOrNull()
    val previous = sessions.lastOrNull { it.epochDay != today }
    val top = last?.let { bestSet(it.sets, statKind(sessions)) }
    val logOpen = vm.logFor == id

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(C.Surface)
            .border(1.dp, C.Border, RoundedCornerShape(16.dp)),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .toggleable(value = isDone, role = Role.Checkbox, onValueChange = { vm.toggleDone(id) })
                    .semantics { contentDescription = "Done: ${info.exercise.name}" },
                contentAlignment = Alignment.Center,
            ) {
                if (isDone) {
                    Box(Modifier.size(26.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                        Icon(AppIcons.Check, contentDescription = null, tint = C.Bg, modifier = Modifier.size(16.dp))
                    }
                } else {
                    Box(Modifier.size(26.dp).border(2.dp, color, CircleShape))
                }
            }
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                Text(
                    info.exercise.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDone) C.Muted2 else C.Text,
                    textDecoration = if (isDone) TextDecoration.LineThrough else null,
                )
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = color)) { append(info.category.name) }
                        if (top != null) append(" · Last " + setLabel(top))
                    },
                    fontSize = 13.sp,
                    color = C.Muted,
                )
            }
            Row(
                Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClickLabel = if (logOpen) "Close logging" else "Log sets") { vm.toggleLog(id) }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(AppIcons.Pencil, contentDescription = null, tint = C.Muted2, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (logOpen) "Close" else "Log", fontSize = 13.sp, color = C.Muted2)
            }
        }
        AnimatedVisibility(visible = logOpen) {
            LogPanel(vm, id, color, previous)
        }
    }
}

@Composable
private fun LogPanel(vm: AppViewModel, exerciseId: String, color: Color, previous: Session?) {
    val tracking = vm.data.trackingFor(exerciseId)
    val wr = Track.WEIGHT_REPS in tracking
    val tm = Track.TIME in tracking
    Column(
        Modifier
            .fillMaxWidth()
            .background(C.Panel)
            .drawBehind { drawLine(C.Border, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Track", fontSize = 12.sp, color = C.Muted2)
            ToggleChip("Weight × reps", wr, color) { vm.toggleTrack(exerciseId, Track.WEIGHT_REPS) }
            ToggleChip("Time", tm, color) { vm.toggleTrack(exerciseId, Track.TIME) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Set", fontSize = 12.sp, color = C.Muted2, modifier = Modifier.width(32.dp))
            if (wr) {
                Text("lb", fontSize = 12.sp, color = C.Muted2, modifier = Modifier.width(76.dp))
                Text("reps", fontSize = 12.sp, color = C.Muted2, modifier = Modifier.width(60.dp))
            }
            if (tm) Text("time", fontSize = 12.sp, color = C.Muted2, modifier = Modifier.width(76.dp))
        }
        vm.draft.forEachIndexed { i, s ->
            val ph = previous?.sets?.let { it.getOrNull(i) ?: it.lastOrNull() }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${i + 1}", fontSize = 14.sp, color = C.Text2, modifier = Modifier.width(32.dp))
                if (wr) {
                    InputField(
                        value = s.weight,
                        onValueChange = { vm.updateDraft(i, s.copy(weight = it)) },
                        modifier = Modifier.width(76.dp).height(40.dp),
                        placeholder = when {
                            ph == null -> ""
                            ph.weight > 0 -> fmtWeight(ph.weight)
                            ph.reps > 0 -> "BW"
                            else -> ""
                        },
                        keyboardType = KeyboardType.Decimal,
                    )
                    InputField(
                        value = s.reps,
                        onValueChange = { vm.updateDraft(i, s.copy(reps = it)) },
                        modifier = Modifier.width(60.dp).height(40.dp),
                        placeholder = if (ph != null && ph.reps > 0) ph.reps.toString() else "",
                        keyboardType = KeyboardType.Number,
                    )
                }
                if (tm) {
                    InputField(
                        value = s.time,
                        onValueChange = { vm.updateDraft(i, s.copy(time = it)) },
                        modifier = Modifier.width(76.dp).height(40.dp),
                        placeholder = if (ph != null && ph.seconds > 0) fmtTime(ph.seconds) else "m:ss",
                        keyboardType = KeyboardType.Number,
                    )
                }
            }
        }
        Text(
            "Grey numbers are from last time. Blank weight means bodyweight. For time, type 130 for 1:30.",
            fontSize = 12.sp,
            color = C.Muted2,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                "+ Add set",
                fontSize = 14.sp,
                color = C.Text2,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = vm::addDraftSet)
                    .padding(horizontal = 4.dp, vertical = 10.dp),
            )
            PrimaryButton("Save sets", onClick = { vm.saveLog(exerciseId) }, height = 40.dp, fontSize = 14.sp, radius = 10.dp)
        }
    }
}
