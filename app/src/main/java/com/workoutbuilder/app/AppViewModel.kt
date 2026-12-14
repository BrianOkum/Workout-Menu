package com.workoutbuilder.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.workoutbuilder.app.data.AppData
import com.workoutbuilder.app.data.Category
import com.workoutbuilder.app.data.Exercise
import com.workoutbuilder.app.data.Gym
import com.workoutbuilder.app.data.Seed
import com.workoutbuilder.app.data.Session
import com.workoutbuilder.app.data.SetEntry
import com.workoutbuilder.app.data.Store
import com.workoutbuilder.app.data.Track
import com.workoutbuilder.app.data.Workout
import com.workoutbuilder.app.data.exerciseIndex
import com.workoutbuilder.app.data.fmtTime
import com.workoutbuilder.app.data.fmtWeight
import com.workoutbuilder.app.data.parseTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.util.UUID

enum class Tab { BUILD, WORKOUTS, STATS }

data class DraftSet(val weight: String = "", val reps: String = "", val time: String = "")

sealed interface AppDialog {
    data class SaveWorkout(val initialName: String) : AppDialog
    data class ExerciseEditor(
        val exerciseId: String?,
        val categoryId: String,
        val initialName: String,
        /** A new exercise is also added to this gym (the one the Build page is filtered to). */
        val addToGymId: String? = null,
    ) : AppDialog
    data class Confirm(
        val title: String,
        val message: String,
        val confirmLabel: String,
        val action: () -> Unit,
    ) : AppDialog
}

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val store = Store(File(app.filesDir, "workout_data.json"))
    private val io = Dispatchers.IO.limitedParallelism(1)

    /** Everything that is saved. Replace it only through [update]. */
    var data by mutableStateOf(store.load() ?: Seed.create())
        private set

    // Screen state (not saved)
    var tab by mutableStateOf(Tab.BUILD)
    var editMode by mutableStateOf(false)
    val selected = mutableStateListOf<String>()
    var editingWorkoutId by mutableStateOf<String?>(null)
    var sheetOpen by mutableStateOf(false)
    var openWorkoutId by mutableStateOf<String?>(null)
    val done = mutableStateMapOf<String, Boolean>()
    var logFor by mutableStateOf<String?>(null)
    val draft = mutableStateListOf<DraftSet>()
    var openStatId by mutableStateOf<String?>(null)
    var dialog by mutableStateOf<AppDialog?>(null)
    var settingsOpen by mutableStateOf(false)
    var editingGymId by mutableStateOf<String?>(null)
    var toast by mutableStateOf<String?>(null)
    private var toastJob: Job? = null

    /** Link to the watch app. Its [GarminLink.status] is shown on the Workouts page. */
    val watch = GarminLink(
        context = app,
        onSyncRequested = { pushToWatch() },
        onWorkoutDone = { id -> workoutDoneOnWatch(id) },
    )
    private var watchPushJob: Job? = null

    init {
        watch.start()
    }

    override fun onCleared() {
        watch.stop()
        super.onCleared()
    }

    private fun update(transform: (AppData) -> AppData) {
        val prev = data
        val next = transform(prev)
        if (next == prev) return
        data = next
        viewModelScope.launch(io) { store.save(next) }
        if (next.workouts != prev.workouts || next.categories != prev.categories) schedulePush()
    }

    // ---------- Watch ----------

    fun pushToWatch() {
        watch.send(watchPayload())
    }

    /** Waits a moment so typing a name doesn't send a message per keystroke. */
    private fun schedulePush() {
        watchPushJob?.cancel()
        watchPushJob = viewModelScope.launch {
            delay(1500)
            pushToWatch()
        }
    }

    private fun watchPayload(): Map<String, Any> {
        val index = data.exerciseIndex()
        val workouts = ArrayList<Any>()
        data.workouts.forEach { w ->
            val exercises = ArrayList<Any>()
            w.exerciseIds.mapNotNull { index[it] }.forEach { exercises.add(arrayListOf(it.exercise.name, it.category.name)) }
            workouts.add(hashMapOf<String, Any>("id" to w.id, "n" to w.name, "e" to exercises))
        }
        return hashMapOf("t" to "workouts", "w" to workouts)
    }

    private fun workoutDoneOnWatch(id: String) {
        val w = data.workouts.firstOrNull { it.id == id } ?: return
        val day = today()
        update { d -> d.copy(workouts = d.workouts.map { if (it.id == id) it.copy(lastDoneEpochDay = day) else it }) }
        showToast("Finished “${w.name}” on your watch")
    }

    private fun newId(prefix: String) = prefix + "-" + UUID.randomUUID().toString().take(8)

    fun today(): Long = LocalDate.now().toEpochDay()

    fun showToast(message: String) {
        toast = message
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            delay(1800)
            toast = null
        }
    }

    fun editingWorkout(): Workout? = data.workouts.firstOrNull { it.id == editingWorkoutId }

    fun selectTab(t: Tab) {
        if (settingsOpen) closeSettings()
        tab = t
        openWorkoutId = null
        openStatId = null
        logFor = null
    }

    // ---------- Back button ----------

    val canHandleBack: Boolean
        get() = dialog != null ||
            (tab == Tab.WORKOUTS && openWorkoutId != null) ||
            (tab == Tab.STATS && openStatId != null) ||
            (tab == Tab.BUILD && (settingsOpen || editMode || sheetOpen))

    fun handleBack() {
        when {
            dialog != null -> dialog = null
            tab == Tab.WORKOUTS && openWorkoutId != null -> closeWorkout()
            tab == Tab.STATS && openStatId != null -> openStatId = null
            tab == Tab.BUILD && settingsOpen && editingGymId != null -> closeGym()
            tab == Tab.BUILD && settingsOpen -> closeSettings()
            tab == Tab.BUILD && editMode -> editMode = false
            tab == Tab.BUILD && sheetOpen -> sheetOpen = false
        }
    }

    // ---------- Build page ----------

    fun toggleEditMode() {
        editMode = !editMode
    }

    fun toggleCollapsed(categoryId: String) = update { d ->
        d.copy(collapsed = if (categoryId in d.collapsed) d.collapsed - categoryId else d.collapsed + categoryId)
    }

    fun toggleSelect(exerciseId: String) {
        if (exerciseId in selected) selected.remove(exerciseId) else selected.add(exerciseId)
    }

    fun moveSelected(from: Int, to: Int) {
        if (from in selected.indices && to in selected.indices && from != to) {
            val item = selected.removeAt(from)
            selected.add(to, item)
        }
    }

    fun clearSelection() {
        selected.clear()
        editingWorkoutId = null
        sheetOpen = false
    }

    fun addCategory() {
        update { d ->
            val used = d.categories.map { it.color }.toSet()
            val color = Seed.PALETTE.firstOrNull { it !in used } ?: Seed.PALETTE.first()
            d.copy(categories = d.categories + Category(newId("c"), "New category", color, emptyList()))
        }
        editMode = true
    }

    fun renameCategory(id: String, name: String) = update { d ->
        d.copy(categories = d.categories.map { if (it.id == id) it.copy(name = name) else it })
    }

    fun recolorCategory(id: String) = update { d ->
        d.copy(categories = d.categories.map { c ->
            if (c.id != id) c else {
                val i = Seed.PALETTE.indexOf(c.color)
                c.copy(color = Seed.PALETTE[(i + 1).mod(Seed.PALETTE.size)])
            }
        })
    }

    fun moveCategory(index: Int, dir: Int) = update { d ->
        val j = index + dir
        if (index !in d.categories.indices || j !in d.categories.indices) d
        else d.copy(categories = d.categories.toMutableList().apply { add(j, removeAt(index)) })
    }

    fun deleteCategory(id: String) {
        val c = data.categories.firstOrNull { it.id == id } ?: return
        val message = if (c.exercises.isEmpty()) "This category is empty."
        else "Its ${c.exercises.size} exercises will be removed from the menu and from saved workouts."
        dialog = AppDialog.Confirm("Delete ${c.name.ifBlank { "this category" }}?", message, "Delete") {
            val ids = c.exercises.map { it.id }.toSet()
            update { d ->
                d.copy(
                    categories = d.categories.filter { it.id != id },
                    workouts = d.workouts.map { w -> w.copy(exerciseIds = w.exerciseIds.filter { it !in ids }) },
                    gyms = d.gyms.map { g -> g.copy(exerciseIds = g.exerciseIds - ids) },
                )
            }
            selected.removeAll { it in ids }
        }
    }

    /** Moves an exercise to [toIndex] within its category (drag to reorder). */
    fun moveExerciseTo(categoryId: String, exerciseId: String, toIndex: Int) = update { d ->
        d.copy(categories = d.categories.map { c ->
            if (c.id != categoryId) c else {
                val from = c.exercises.indexOfFirst { it.id == exerciseId }
                if (from < 0 || toIndex !in c.exercises.indices || from == toIndex) c
                else c.copy(exercises = c.exercises.toMutableList().apply { add(toIndex, removeAt(from)) })
            }
        })
    }

    fun openAddExercise(categoryId: String) {
        val gymId = if (editMode) null else data.activeGym()?.id
        dialog = AppDialog.ExerciseEditor(null, categoryId, "", addToGymId = gymId)
    }

    fun openEditExercise(exerciseId: String) {
        val info = data.exerciseIndex()[exerciseId] ?: return
        dialog = AppDialog.ExerciseEditor(exerciseId, info.category.id, info.exercise.name)
    }

    fun saveExercise(exerciseId: String?, name: String, categoryId: String, addToGymId: String? = null) {
        val clean = name.trim()
        dialog = null
        if (clean.isEmpty()) return
        if (exerciseId == null) {
            val newExercise = Exercise(newId("x"), clean)
            update { d ->
                d.copy(
                    categories = d.categories.map {
                        if (it.id == categoryId) it.copy(exercises = it.exercises + newExercise) else it
                    },
                    collapsed = d.collapsed - categoryId,
                    gyms = d.gyms.map { g -> if (g.id == addToGymId) g.copy(exerciseIds = g.exerciseIds + newExercise.id) else g },
                )
            }
            showToast("Added $clean")
        } else {
            val ex = Exercise(exerciseId, clean)
            update { d ->
                d.copy(categories = d.categories.map { c ->
                    val had = c.exercises.any { it.id == exerciseId }
                    when {
                        c.id == categoryId && had -> c.copy(exercises = c.exercises.map { if (it.id == exerciseId) ex else it })
                        c.id == categoryId -> c.copy(exercises = c.exercises + ex)
                        had -> c.copy(exercises = c.exercises.filter { it.id != exerciseId })
                        else -> c
                    }
                })
            }
        }
    }

    fun deleteExercise(exerciseId: String) {
        val info = data.exerciseIndex()[exerciseId] ?: return
        dialog = AppDialog.Confirm(
            "Delete ${info.exercise.name}?",
            "It will be removed from the menu and from saved workouts.",
            "Delete",
        ) {
            update { d ->
                d.copy(
                    categories = d.categories.map { c -> c.copy(exercises = c.exercises.filter { it.id != exerciseId }) },
                    workouts = d.workouts.map { w -> w.copy(exerciseIds = w.exerciseIds.filter { it != exerciseId }) },
                    gyms = d.gyms.map { g -> g.copy(exerciseIds = g.exerciseIds - exerciseId) },
                )
            }
            selected.remove(exerciseId)
        }
    }

    // ---------- Gyms (Settings) ----------

    fun openSettings() {
        settingsOpen = true
        editMode = false
    }

    fun closeSettings() {
        if (editingGymId != null) closeGym()
        settingsOpen = false
    }

    fun setActiveGym(id: String?) = update { d -> d.copy(activeGymId = id) }

    fun addGym() {
        val id = newId("g")
        update { d -> d.copy(gyms = d.gyms + Gym(id, "", emptySet())) }
        editingGymId = id
    }

    fun openGym(id: String) {
        settingsOpen = true
        editingGymId = id
    }

    /** Leaves the gym editor; a gym left without a name gets "Gym N". */
    fun closeGym() {
        val id = editingGymId
        editingGymId = null
        if (id == null) return
        update { d ->
            d.copy(gyms = d.gyms.mapIndexed { i, g -> if (g.id == id && g.name.isBlank()) g.copy(name = "Gym ${i + 1}") else g })
        }
    }

    fun renameGym(id: String, name: String) = update { d ->
        d.copy(gyms = d.gyms.map { if (it.id == id) it.copy(name = name) else it })
    }

    fun toggleGymExercise(gymId: String, exerciseId: String) = update { d ->
        d.copy(gyms = d.gyms.map { g ->
            if (g.id != gymId) g
            else g.copy(exerciseIds = if (exerciseId in g.exerciseIds) g.exerciseIds - exerciseId else g.exerciseIds + exerciseId)
        })
    }

    /** Adds the whole category to the gym, or removes it if the gym already has all of it. */
    fun toggleGymCategory(gymId: String, categoryId: String) = update { d ->
        val ids = d.categories.firstOrNull { it.id == categoryId }?.exercises?.map { it.id }?.toSet().orEmpty()
        if (ids.isEmpty()) return@update d
        d.copy(gyms = d.gyms.map { g ->
            if (g.id != gymId) g
            else if (g.exerciseIds.containsAll(ids)) g.copy(exerciseIds = g.exerciseIds - ids)
            else g.copy(exerciseIds = g.exerciseIds + ids)
        })
    }

    fun deleteGym(id: String) {
        val g = data.gyms.firstOrNull { it.id == id } ?: return
        dialog = AppDialog.Confirm(
            "Delete ${g.name.ifBlank { "this gym" }}?",
            "Your exercises and workouts aren't affected.",
            "Delete",
        ) {
            editingGymId = null
            update { d ->
                d.copy(gyms = d.gyms.filter { it.id != id }, activeGymId = if (d.activeGymId == id) null else d.activeGymId)
            }
        }
    }

    // ---------- Saving workouts ----------

    fun openSaveDialog() {
        dialog = AppDialog.SaveWorkout(editingWorkout()?.name ?: "")
    }

    fun saveWorkout(name: String) {
        val index = data.exerciseIndex()
        val ids = selected.filter { index.containsKey(it) }
        dialog = null
        if (ids.isEmpty()) return
        val editing = editingWorkout()
        val finalName = name.trim().ifEmpty { "Workout ${data.workouts.size + 1}" }
        update { d ->
            if (editing != null) {
                d.copy(workouts = d.workouts.map { if (it.id == editing.id) it.copy(name = finalName, exerciseIds = ids) else it })
            } else {
                d.copy(workouts = listOf(Workout(newId("w"), finalName, ids)) + d.workouts)
            }
        }
        selected.clear()
        editingWorkoutId = null
        sheetOpen = false
        editMode = false
        tab = Tab.WORKOUTS
        openWorkoutId = null
        showToast(if (editing != null) "Updated “$finalName”" else "Saved “$finalName”")
    }

    // ---------- Doing a workout ----------

    fun openWorkout(id: String) {
        openWorkoutId = id
        done.clear()
        logFor = null
    }

    fun closeWorkout() {
        openWorkoutId = null
        logFor = null
    }

    fun editWorkout(id: String) {
        val w = data.workouts.firstOrNull { it.id == id } ?: return
        editingWorkoutId = id
        selected.clear()
        selected.addAll(w.exerciseIds)
        tab = Tab.BUILD
        openWorkoutId = null
        logFor = null
        editMode = false
        sheetOpen = true
    }

    fun deleteWorkout(id: String) {
        val w = data.workouts.firstOrNull { it.id == id } ?: return
        dialog = AppDialog.Confirm("Delete ${w.name}?", "Logged stats are kept.", "Delete") {
            update { d -> d.copy(workouts = d.workouts.filter { it.id != id }) }
            if (openWorkoutId == id) closeWorkout()
            if (editingWorkoutId == id) clearSelection()
        }
    }

    fun toggleDone(exerciseId: String) {
        done[exerciseId] = !(done[exerciseId] ?: false)
    }

    fun toggleLog(exerciseId: String) {
        if (logFor == exerciseId) {
            logFor = null
            return
        }
        logFor = exerciseId
        draft.clear()
        val sessions = data.history[exerciseId].orEmpty()
        val todays = sessions.lastOrNull()?.takeIf { it.epochDay == today() }
        if (todays != null) {
            draft.addAll(todays.sets.map {
                DraftSet(
                    weight = if (it.weight > 0) fmtWeight(it.weight) else "",
                    reps = if (it.reps > 0) it.reps.toString() else "",
                    time = if (it.seconds > 0) fmtTime(it.seconds) else "",
                )
            })
        } else {
            repeat(sessions.lastOrNull()?.sets?.size ?: 1) { draft.add(DraftSet()) }
        }
    }

    fun toggleTrack(exerciseId: String, t: Track) = update { d ->
        val cur = d.trackingFor(exerciseId)
        val next = if (t in cur) cur - t else cur + t
        if (next.isEmpty()) d else d.copy(tracking = d.tracking + (exerciseId to next))
    }

    fun updateDraft(i: Int, s: DraftSet) {
        if (i in draft.indices) draft[i] = s
    }

    fun addDraftSet() {
        draft.add(DraftSet())
    }

    fun saveLog(exerciseId: String) {
        val tr = data.trackingFor(exerciseId)
        val wr = Track.WEIGHT_REPS in tr
        val tm = Track.TIME in tr
        val sets = draft.mapNotNull { s ->
            val w = if (wr) s.weight.toDoubleOrNull() ?: 0.0 else 0.0
            val r = if (wr) s.reps.toIntOrNull() ?: 0 else 0
            val sec = if (tm) parseTime(s.time) else 0
            if (r <= 0 && sec <= 0) null else SetEntry(w, r, sec)
        }
        logFor = null
        if (sets.isEmpty()) return
        val day = today()
        update { d ->
            val list = (d.history[exerciseId].orEmpty().filter { it.epochDay != day } + Session(day, sets))
                .sortedBy { it.epochDay }
            d.copy(history = d.history + (exerciseId to list))
        }
        done[exerciseId] = true
        showToast("Logged ${sets.size} ${if (sets.size == 1) "set" else "sets"}")
    }

    fun finishWorkout() {
        val id = openWorkoutId ?: return
        val day = today()
        update { d -> d.copy(workouts = d.workouts.map { if (it.id == id) it.copy(lastDoneEpochDay = day) else it }) }
        closeWorkout()
        done.clear()
        showToast("Workout finished")
    }

    // ---------- Stats ----------

    fun openStat(exerciseId: String) {
        openStatId = exerciseId
    }

    fun closeStat() {
        openStatId = null
    }
}
