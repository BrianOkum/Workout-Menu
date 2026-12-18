package com.workoutbuilder.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.workoutbuilder.app.AppDialog
import com.workoutbuilder.app.AppViewModel

@Composable
fun DialogHost(vm: AppViewModel, dialog: AppDialog) {
    when (dialog) {
        is AppDialog.SaveWorkout -> SaveWorkoutSheet(vm, dialog)
        is AppDialog.RenameWorkout -> RenameWorkoutSheet(vm, dialog)
        is AppDialog.ExerciseEditor -> ExerciseEditorSheet(vm, dialog)
        is AppDialog.Confirm -> AlertDialog(
            onDismissRequest = { vm.dialog = null },
            confirmButton = {
                TextButton(onClick = {
                    dialog.action()
                    vm.dialog = null
                }) { Text(dialog.confirmLabel, color = C.Danger, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { vm.dialog = null }) { Text("Cancel", color = C.Text) }
            },
            title = { Text(dialog.title, color = C.Text) },
            text = { Text(dialog.message, color = C.Muted) },
            containerColor = C.Surface,
        )
    }
}

/** A sheet that slides over the app from the bottom, with a dimmed backdrop. */
@Composable
private fun BottomOverlay(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(C.Surface)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

@Composable
private fun SaveWorkoutSheet(vm: AppViewModel, dialog: AppDialog.SaveWorkout) {
    var name by remember(dialog) { mutableStateOf(dialog.initialName) }
    val focus = remember { FocusRequester() }
    val editing = dialog.editing
    val count = vm.newPick.ids.size
    BottomOverlay(onDismiss = { vm.dialog = null }) {
        Text(if (editing) "Update workout" else "Save workout", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = C.Text)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Name", fontSize = 13.sp, color = C.Muted)
            InputField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth().height(48.dp).focusRequester(focus),
                placeholder = "e.g. Push day",
                capitalization = KeyboardCapitalization.Words,
                radius = 12.dp,
            )
        }
        Text(
            "$count ${if (count == 1) "exercise" else "exercises"}, in the order listed",
            fontSize = 14.sp,
            color = C.Muted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton("Cancel", onClick = { vm.dialog = null }, modifier = Modifier.weight(1f))
            PrimaryButton("Save", onClick = { vm.saveWorkout(name) }, modifier = Modifier.weight(1f))
        }
    }
    LaunchedEffect(dialog) { runCatching { focus.requestFocus() } }
}

@Composable
private fun RenameWorkoutSheet(vm: AppViewModel, dialog: AppDialog.RenameWorkout) {
    var name by remember(dialog) { mutableStateOf(dialog.initialName) }
    val focus = remember { FocusRequester() }
    BottomOverlay(onDismiss = { vm.dialog = null }) {
        Text("Rename workout", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = C.Text)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Name", fontSize = 13.sp, color = C.Muted)
            InputField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth().height(48.dp).focusRequester(focus),
                placeholder = "e.g. Push day",
                capitalization = KeyboardCapitalization.Words,
                radius = 12.dp,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton("Cancel", onClick = { vm.dialog = null }, modifier = Modifier.weight(1f))
            PrimaryButton("Save", onClick = { vm.renameWorkout(dialog.workoutId, name) }, modifier = Modifier.weight(1f))
        }
    }
    LaunchedEffect(dialog) { runCatching { focus.requestFocus() } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseEditorSheet(vm: AppViewModel, dialog: AppDialog.ExerciseEditor) {
    var name by remember(dialog) { mutableStateOf(dialog.initialName) }
    var categoryId by remember(dialog) { mutableStateOf(dialog.categoryId) }
    val focus = remember { FocusRequester() }
    val isNew = dialog.exerciseId == null
    BottomOverlay(onDismiss = { vm.dialog = null }) {
        Text(if (isNew) "New exercise" else "Edit exercise", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = C.Text)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Name", fontSize = 13.sp, color = C.Muted)
            InputField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth().height(48.dp).focusRequester(focus),
                placeholder = "e.g. Cable Fly",
                capitalization = KeyboardCapitalization.Words,
                radius = 12.dp,
            )
        }
        Text("Category", fontSize = 13.sp, color = C.Muted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            vm.data.categories.forEach { c ->
                val color = Color(c.color)
                val on = c.id == categoryId
                Box(
                    Modifier
                        .height(40.dp)
                        .clip(Pill)
                        .background(if (on) color else Color.Transparent)
                        .border(1.dp, if (on) color else color.copy(alpha = 0.5f), Pill)
                        .clickable(role = Role.RadioButton) { categoryId = c.id }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(c.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (on) C.Bg else C.Text)
                }
            }
        }
        if (!isNew) {
            Text(
                "Delete exercise",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = C.Danger,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button) { vm.deleteExercise(dialog.exerciseId) }
                    .padding(vertical = 8.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton("Cancel", onClick = { vm.dialog = null }, modifier = Modifier.weight(1f))
            PrimaryButton(
                if (isNew) "Add exercise" else "Save",
                onClick = { vm.saveExercise(dialog.exerciseId, name, categoryId, dialog.addToGymId) },
                modifier = Modifier.weight(1f),
            )
        }
    }
    LaunchedEffect(dialog) { if (isNew) runCatching { focus.requestFocus() } }
}

