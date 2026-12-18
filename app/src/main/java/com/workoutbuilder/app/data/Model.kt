package com.workoutbuilder.app.data

/** What an exercise's optional log asks for. Either or both can be on. */
enum class Track { WEIGHT_REPS, TIME }

data class Exercise(val id: String, val name: String)

data class Category(
    val id: String,
    val name: String,
    /** ARGB, e.g. 0xFF5EA2FF */
    val color: Long,
    val exercises: List<Exercise>,
)

data class Workout(
    val id: String,
    val name: String,
    /** In workout order. */
    val exerciseIds: List<String>,
    val lastDoneEpochDay: Long? = null,
)

/** One logged set. 0 means "not recorded" for each field. Weight is in lb. */
/** A gym and the exercises it has. Used only to filter the Build page; entirely optional. */
data class Gym(val id: String, val name: String, val exerciseIds: Set<String>)

data class SetEntry(val weight: Double = 0.0, val reps: Int = 0, val seconds: Int = 0)

data class Session(val epochDay: Long, val sets: List<SetEntry>)

data class AppData(
    val categories: List<Category> = emptyList(),
    val workouts: List<Workout> = emptyList(),
    /** Exercise id -> sessions, oldest first. */
    val history: Map<String, List<Session>> = emptyMap(),
    /** Exercise id -> what its log asks for. Missing = weight × reps. */
    val tracking: Map<String, Set<Track>> = emptyMap(),
    /** Category ids collapsed on the Build page. */
    val collapsed: Set<String> = emptySet(),
    val gyms: List<Gym> = emptyList(),
    /** Gym the Build page is filtered to; null = show everything. */
    val activeGymId: String? = null,
    /** The latest Quick create workout (sent to the watch, not saved). Replaced by each Sync. */
    val quick: Workout? = null,
) {
    fun trackingFor(exerciseId: String): Set<Track> = tracking[exerciseId] ?: setOf(Track.WEIGHT_REPS)

    fun activeGym(): Gym? = gyms.firstOrNull { it.id == activeGymId }

    /** A saved workout or the quick workout, by id. */
    fun workoutById(id: String?): Workout? =
        if (id == null) null else if (quick?.id == id) quick else workouts.firstOrNull { it.id == id }
}

data class ExerciseInfo(val exercise: Exercise, val category: Category)

fun AppData.exerciseIndex(): Map<String, ExerciseInfo> = buildMap {
    categories.forEach { c -> c.exercises.forEach { e -> put(e.id, ExerciseInfo(e, c)) } }
}
