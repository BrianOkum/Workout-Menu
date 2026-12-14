package com.workoutbuilder.app.data

/** First-launch content. Everything here can be renamed, recolored, reordered or deleted in the app. */
object Seed {
    val PALETTE: List<Long> = listOf(
        0xFF5EA2FF, // blue
        0xFFFF9F43, // orange
        0xFF5FDCA0, // green
        0xFFFF7EB6, // pink
        0xFFF2C94C, // yellow
        0xFFB79CFF, // violet
        0xFF4FD1E8, // cyan
        0xFFFF6B6B, // coral
    )

    fun create(): AppData = AppData(
        categories = listOf(
            category(
                "machines", "Machines", PALETTE[0],
                "leg-press" to "Leg Press", "lat-pulldown" to "Lat Pulldown", "seated-row" to "Seated Row",
                "chest-press" to "Chest Press", "leg-curl" to "Leg Curl", "leg-extension" to "Leg Extension",
            ),
            category(
                "rack", "Rack", PALETTE[1],
                "back-squat" to "Back Squat", "bench-press" to "Bench Press", "overhead-press" to "Overhead Press",
                "deadlift" to "Deadlift", "barbell-row" to "Barbell Row",
            ),
            category(
                "bodyweight", "Bodyweight", PALETTE[2],
                "pull-up" to "Pull-up", "dip" to "Dip", "push-up" to "Push-up", "plank" to "Plank",
                "hanging-leg-raise" to "Hanging Leg Raise", "walking-lunge" to "Walking Lunge",
            ),
            category(
                "plyometrics", "Plyometrics", PALETTE[3],
                "box-jump" to "Box Jump", "broad-jump" to "Broad Jump", "lateral-bound" to "Lateral Bound",
                "skater-hop" to "Skater Hop", "depth-jump" to "Depth Jump",
            ),
        ),
        tracking = mapOf("plank" to setOf(Track.TIME)),
    )

    private fun category(id: String, name: String, color: Long, vararg exercises: Pair<String, String>) =
        Category(id, name, color, exercises.map { Exercise(it.first, it.second) })
}
