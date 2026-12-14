package com.workoutbuilder.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.workoutbuilder.app.AppViewModel
import com.workoutbuilder.app.data.ExerciseInfo
import com.workoutbuilder.app.data.Session
import com.workoutbuilder.app.data.bestSet
import com.workoutbuilder.app.data.chartLabel
import com.workoutbuilder.app.data.dayLabel
import com.workoutbuilder.app.data.exerciseIndex
import com.workoutbuilder.app.data.metricLabel
import com.workoutbuilder.app.data.sessionMetric
import com.workoutbuilder.app.data.setLabel
import com.workoutbuilder.app.data.statKind

@Composable
fun StatsScreen(vm: AppViewModel) {
    val data = vm.data
    val index = remember(data) { data.exerciseIndex() }
    val openId = vm.openStatId
    val openInfo = openId?.let { index[it] }
    val openSessions = openId?.let { data.history[it] }.orEmpty()
    if (openInfo != null && openSessions.isNotEmpty()) {
        StatDetail(vm, openInfo, openSessions)
    } else {
        StatList(vm, index)
    }
}

@Composable
private fun StatList(vm: AppViewModel, index: Map<String, ExerciseInfo>) {
    val history = vm.data.history
    val today = vm.today()
    val ids = history.keys
        .filter { index.containsKey(it) && history[it].orEmpty().isNotEmpty() }
        .sortedByDescending { history.getValue(it).last().epochDay }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Stats", "Only exercises you've chosen to log show up here.")
        if (ids.isEmpty()) {
            Text(
                "Nothing logged yet. In a workout, tap Log on an exercise whenever you want to record it.",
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
            items(ids, key = { it }) { id ->
                val info = index.getValue(id)
                val sessions = history.getValue(id)
                val kind = statKind(sessions)
                val last = sessions.last()
                val color = Color(info.category.color)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(C.Surface)
                        .border(1.dp, C.Border, RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button) { vm.openStat(id) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(info.exercise.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = C.Text)
                        val top = bestSet(last.sets, kind)
                        Text(
                            "Last ${dayLabel(last.epochDay, today)}" + (top?.let { " · top set ${setLabel(it)}" } ?: ""),
                            fontSize = 13.sp,
                            color = C.Muted,
                        )
                        Text(
                            "${info.category.name} · ${sessions.size} ${if (sessions.size == 1) "session" else "sessions"}",
                            fontSize = 12.sp,
                            color = color,
                        )
                    }
                    Sparkline(sessions.map { sessionMetric(it, kind) }, color, Modifier.size(width = 96.dp, height = 40.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatDetail(vm: AppViewModel, info: ExerciseInfo, sessions: List<Session>) {
    val today = vm.today()
    val color = Color(info.category.color)
    val kind = statKind(sessions)
    val values = sessions.map { sessionMetric(it, kind) }
    val best = bestSet(sessions.flatMap { it.sets }, kind)
    Column(Modifier.fillMaxSize()) {
        BackRow("Stats", onBack = vm::closeStat)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column {
                Text(info.exercise.name, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = C.Text)
                Text(info.category.name, fontSize = 14.sp, color = color)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBox("Best set", best?.let { setLabel(it) } ?: "–", Modifier.weight(1f))
                StatBox("Sessions", sessions.size.toString(), Modifier.weight(1f))
                StatBox("Last", dayLabel(sessions.last().epochDay, today), Modifier.weight(1f))
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(C.Surface)
                    .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(chartLabel(kind), fontSize = 13.sp, color = C.Muted)
                    if (values.size > 1) {
                        Text(
                            "${metricLabel(values.min(), kind)}–${metricLabel(values.max(), kind)}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = C.Text2,
                        )
                    }
                }
                Sparkline(values, color, Modifier.fillMaxWidth().height(140.dp), pad = 16.dp, dots = true)
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(dayLabel(sessions.first().epochDay, today), fontSize = 12.sp, color = C.Muted2)
                    if (sessions.size > 1) Text(dayLabel(sessions.last().epochDay, today), fontSize = 12.sp, color = C.Muted2)
                }
            }
            Text(
                "HISTORY",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.06.em,
                color = C.Muted,
                modifier = Modifier.padding(top = 4.dp),
            )
            sessions.asReversed().forEach { s ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .drawBehind { drawLine(Color(0xFF23272E), Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(dayLabel(s.epochDay, today), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = C.Text)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        s.sets.forEach { set ->
                            Text(
                                setLabel(set, unit = true),
                                fontSize = 13.sp,
                                color = C.Text,
                                modifier = Modifier.clip(Pill).background(C.Surface2).padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(C.Surface).padding(12.dp)) {
        Text(label, fontSize = 12.sp, color = C.Muted)
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = C.Text)
    }
}

