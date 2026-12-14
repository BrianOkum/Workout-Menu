package com.workoutbuilder.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.workoutbuilder.app.AppViewModel
import com.workoutbuilder.app.data.Category
import com.workoutbuilder.app.data.Gym
import com.workoutbuilder.app.data.exerciseIndex

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val gym = vm.data.gyms.firstOrNull { it.id == vm.editingGymId }
    if (gym != null) GymEditor(vm, gym) else SettingsHome(vm)
}

@Composable
private fun SettingsHome(vm: AppViewModel) {
    val data = vm.data
    val index = remember(data) { data.exerciseIndex() }
    Column(Modifier.fillMaxSize()) {
        BackRow("Build", onBack = vm::closeSettings)
        Text(
            "Settings",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = C.Text,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
        )
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "gyms-header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("GYMS", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.06.em, color = C.Muted)
                    Text(
                        "Optional. Give each gym the exercises it has, then pick that gym on the Build page to see only what's there.",
                        fontSize = 14.sp,
                        color = C.Muted,
                    )
                }
            }
            items(data.gyms, key = { it.id }) { g ->
                val count = g.exerciseIds.count { index.containsKey(it) }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(C.Surface)
                        .border(1.dp, C.Border, RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button) { vm.openGym(g.id) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(g.name.ifBlank { "Untitled gym" }, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = C.Text)
                        Text(
                            "$count ${if (count == 1) "exercise" else "exercises"}" + if (g.id == data.activeGymId) " · selected on Build" else "",
                            fontSize = 13.sp,
                            color = C.Muted,
                        )
                    }
                    Icon(AppIcons.ChevronLeft, contentDescription = null, tint = C.Muted2, modifier = Modifier.size(20.dp).rotate(180f))
                }
            }
            item(key = "add-gym") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .dashedBorder(C.Border2, 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button, onClick = vm::addGym),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(AppIcons.Plus, contentDescription = null, tint = C.Muted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add gym", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = C.Muted)
                }
            }
        }
    }
}

@Composable
private fun GymEditor(vm: AppViewModel, gym: Gym) {
    val data = vm.data
    val index = remember(data) { data.exerciseIndex() }
    val selectedCount = gym.exerciseIds.count { index.containsKey(it) }
    Column(Modifier.fillMaxSize()) {
        BackRow("Settings", onBack = vm::closeGym) {
            Text(
                "Delete gym",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = C.Danger,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button) { vm.deleteGym(gym.id) }
                    .padding(horizontal = 8.dp, vertical = 12.dp),
            )
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "name") {
                Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Gym name", fontSize = 13.sp, color = C.Muted)
                    InputField(
                        value = gym.name,
                        onValueChange = { vm.renameGym(gym.id, it) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        placeholder = "e.g. Downtown gym",
                        capitalization = KeyboardCapitalization.Words,
                        radius = 12.dp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Tap a category name to add or remove all of it, or tap exercises one at a time. " +
                            "$selectedCount ${if (selectedCount == 1) "exercise" else "exercises"} selected.",
                        fontSize = 13.sp,
                        color = C.Muted,
                    )
                }
            }
            items(data.categories, key = { it.id }) { cat -> GymCategory(vm, gym, cat) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GymCategory(vm: AppViewModel, gym: Gym, cat: Category) {
    val color = Color(cat.color)
    val total = cat.exercises.size
    val inGym = cat.exercises.count { it.id in gym.exerciseIds }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(color.copy(alpha = 0.08f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Checkbox, enabled = total > 0) { vm.toggleGymCategory(gym.id, cat.id) }
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Filled = all of it, dash = some, outline = none.
            Box(
                Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (inGym > 0) color else Color.Transparent)
                    .border(2.dp, color, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    total > 0 && inGym == total -> Icon(AppIcons.Check, contentDescription = null, tint = C.Bg, modifier = Modifier.size(16.dp))
                    inGym > 0 -> Icon(AppIcons.Minus, contentDescription = null, tint = C.Bg, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                cat.name.uppercase(),
                color = color,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.04.em,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text("$inGym of $total", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.Muted)
        }
        if (total > 0) {
            FlowRow(
                Modifier.fillMaxWidth().padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                cat.exercises.forEach { ex ->
                    SelectBubble(ex.name, ex.id in gym.exerciseIds, color) { vm.toggleGymExercise(gym.id, ex.id) }
                }
            }
        }
    }
}
