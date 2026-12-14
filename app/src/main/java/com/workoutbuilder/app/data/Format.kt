package com.workoutbuilder.app.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

fun fmtWeight(w: Double): String = if (w % 1.0 == 0.0) w.toLong().toString() else w.toString()

fun fmtTime(seconds: Int): String = String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)

/**
 * Accepts "1:30", or digits typed like a microwave timer: "45" = 0:45, "130" = 1:30, "90" = 1:30.
 */
fun parseTime(raw: String): Int {
    val s = raw.trim()
    if (s.isEmpty()) return 0
    if (':' in s) {
        val parts = s.split(':')
        return (parts[0].toIntOrNull() ?: 0) * 60 + (parts.getOrNull(1)?.toIntOrNull() ?: 0)
    }
    val digits = s.filter { it.isDigit() }.take(6)
    if (digits.isEmpty()) return 0
    return if (digits.length <= 2) digits.toInt()
    else digits.dropLast(2).toInt() * 60 + digits.takeLast(2).toInt()
}

/** "135 × 10", "BW × 8", "50 lb · 1:00", "0:45". With [unit], weights read "135 lb × 10". */
fun setLabel(s: SetEntry, unit: Boolean = false): String {
    val parts = mutableListOf<String>()
    if (s.reps > 0) {
        val w = if (s.weight > 0) fmtWeight(s.weight) + (if (unit) " lb" else "") else "BW"
        parts += "$w × ${s.reps}"
    } else if (s.weight > 0) {
        parts += fmtWeight(s.weight) + " lb"
    }
    if (s.seconds > 0) parts += fmtTime(s.seconds)
    return parts.joinToString(" · ")
}

enum class StatKind { WEIGHT, REPS, TIME }

/** Which number best describes progress for this exercise's history. */
fun statKind(sessions: List<Session>): StatKind = when {
    sessions.any { s -> s.sets.any { it.weight > 0 } } -> StatKind.WEIGHT
    sessions.any { s -> s.sets.any { it.reps > 0 } } -> StatKind.REPS
    else -> StatKind.TIME
}

fun SetEntry.value(k: StatKind): Double = when (k) {
    StatKind.WEIGHT -> weight
    StatKind.REPS -> reps.toDouble()
    StatKind.TIME -> seconds.toDouble()
}

fun bestSet(sets: List<SetEntry>, k: StatKind): SetEntry? =
    sets.maxWithOrNull(compareBy<SetEntry> { it.value(k) }.thenBy { it.reps }.thenBy { it.seconds })

fun sessionMetric(s: Session, k: StatKind): Double = s.sets.maxOfOrNull { it.value(k) } ?: 0.0

fun metricLabel(v: Double, k: StatKind): String = when (k) {
    StatKind.WEIGHT -> fmtWeight(v)
    StatKind.REPS -> v.toInt().toString()
    StatKind.TIME -> fmtTime(v.toInt())
}

fun chartLabel(k: StatKind): String = when (k) {
    StatKind.WEIGHT -> "Heaviest set per session (lb)"
    StatKind.REPS -> "Most reps per session"
    StatKind.TIME -> "Longest set per session"
}

private val monthDay = DateTimeFormatter.ofPattern("MMM d", Locale.US)
private val monthDayYear = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

fun dayLabel(epochDay: Long, today: Long): String {
    if (epochDay == today) return "Today"
    if (epochDay == today - 1) return "Yesterday"
    val date = LocalDate.ofEpochDay(epochDay)
    return if (date.year == LocalDate.ofEpochDay(today).year) date.format(monthDay) else date.format(monthDayYear)
}
