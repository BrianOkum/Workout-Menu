package com.workoutbuilder.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.workoutbuilder.app.AppViewModel
import com.workoutbuilder.app.BuildMode
import com.workoutbuilder.app.Tab

@Composable
fun AppRoot(vm: AppViewModel = viewModel()) {
    BackHandler(enabled = vm.canHandleBack) { vm.handleBack() }

    Box(Modifier.fillMaxSize().background(C.Bg).imePadding()) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth().statusBarsPadding()) {
                when (vm.tab) {
                    Tab.BUILD -> if (vm.settingsOpen) SettingsScreen(vm) else BuildScreen(vm, BuildMode.QUICK)
                    Tab.WORKOUTS -> vm.composing?.let { BuildScreen(vm, it) } ?: WorkoutsScreen(vm)
                    Tab.STATS -> StatsScreen(vm)
                }
            }
            BottomNav(vm)
        }

        vm.dialog?.let { DialogHost(vm, it) }

        vm.toast?.let { message ->
            Box(
                Modifier.fillMaxWidth().statusBarsPadding().padding(top = 14.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Text(
                    message,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = C.Bg,
                    modifier = Modifier.clip(Pill).background(C.Text).padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun BottomNav(vm: AppViewModel) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(C.Nav)
            .drawBehind { drawLine(C.Border, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
            .navigationBarsPadding()
            .height(72.dp),
    ) {
        NavItem(AppIcons.Build, "Build", vm.tab == Tab.BUILD, Modifier.weight(1f)) { vm.selectTab(Tab.BUILD) }
        NavItem(AppIcons.Workouts, "Workouts", vm.tab == Tab.WORKOUTS, Modifier.weight(1f)) { vm.selectTab(Tab.WORKOUTS) }
        NavItem(AppIcons.Stats, "Stats", vm.tab == Tab.STATS, Modifier.weight(1f)) { vm.selectTab(Tab.STATS) }
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val color = if (selected) C.Text else C.Muted2
    Column(
        modifier.fillMaxHeight().selectable(selected = selected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(width = 56.dp, height = 30.dp)
                .clip(Pill)
                .background(if (selected) C.Border else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}
