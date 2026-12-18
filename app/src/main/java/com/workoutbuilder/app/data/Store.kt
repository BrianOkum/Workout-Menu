package com.workoutbuilder.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Keeps everything in one small JSON file in the app's private storage.
 * Android's auto backup includes this folder by default.
 */
class Store(private val file: File) {

    fun load(): AppData? {
        if (!file.exists()) return null
        return try {
            Codec.decode(file.readText())
        } catch (e: Exception) {
            // Keep the unreadable file instead of silently overwriting it.
            file.copyTo(File(file.parentFile, file.name + ".unreadable"), overwrite = true)
            null
        }
    }

    fun save(data: AppData) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(Codec.encode(data))
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText())
            tmp.delete()
        }
    }
}

object Codec {
    private const val VERSION = 1

    fun encode(d: AppData): String {
        val root = JSONObject()
        root.put("version", VERSION)
        root.put("categories", JSONArray().apply {
            d.categories.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("color", c.color)
                    put("exercises", JSONArray().apply {
                        c.exercises.forEach { e -> put(JSONObject().put("id", e.id).put("name", e.name)) }
                    })
                })
            }
        })
        root.put("workouts", JSONArray().apply { d.workouts.forEach { put(workoutJson(it)) } })
        d.quick?.let { root.put("quick", workoutJson(it)) }
        root.put("history", JSONObject().apply {
            d.history.forEach { (exerciseId, sessions) ->
                put(exerciseId, JSONArray().apply {
                    sessions.forEach { s ->
                        put(JSONObject().apply {
                            put("day", s.epochDay)
                            put("sets", JSONArray().apply {
                                s.sets.forEach { set ->
                                    put(JSONArray().put(set.weight).put(set.reps).put(set.seconds))
                                }
                            })
                        })
                    }
                })
            }
        })
        root.put("tracking", JSONObject().apply {
            d.tracking.forEach { (k, v) -> put(k, JSONArray(v.map { it.name })) }
        })
        root.put("collapsed", JSONArray(d.collapsed.toList()))
        root.put("gyms", JSONArray().apply {
            d.gyms.forEach { g ->
                put(JSONObject().put("id", g.id).put("name", g.name).put("exerciseIds", JSONArray(g.exerciseIds.toList())))
            }
        })
        d.activeGymId?.let { root.put("activeGym", it) }
        return root.toString()
    }

    fun decode(text: String): AppData {
        val root = JSONObject(text)
        val categories = root.optJSONArray("categories").objects().map { c ->
            Category(
                id = c.getString("id"),
                name = c.getString("name"),
                color = c.getLong("color"),
                exercises = c.optJSONArray("exercises").objects().map { Exercise(it.getString("id"), it.getString("name")) },
            )
        }
        val workouts = root.optJSONArray("workouts").objects().map { workoutFrom(it) }
        val quick = root.optJSONObject("quick")?.let { workoutFrom(it) }
        val history = mutableMapOf<String, List<Session>>()
        root.optJSONObject("history")?.let { h ->
            h.keys().forEach { exerciseId ->
                history[exerciseId] = h.getJSONArray(exerciseId).objects().map { s ->
                    Session(
                        epochDay = s.getLong("day"),
                        sets = s.getJSONArray("sets").arrays().map { a ->
                            SetEntry(a.optDouble(0, 0.0), a.optInt(1, 0), a.optInt(2, 0))
                        },
                    )
                }.sortedBy { it.epochDay }
            }
        }
        val tracking = mutableMapOf<String, Set<Track>>()
        root.optJSONObject("tracking")?.let { t ->
            t.keys().forEach { exerciseId ->
                val set = t.getJSONArray(exerciseId).strings()
                    .mapNotNull { name -> Track.entries.firstOrNull { it.name == name } }
                    .toSet()
                if (set.isNotEmpty()) tracking[exerciseId] = set
            }
        }
        val collapsed = root.optJSONArray("collapsed").strings().toSet()
        val gyms = root.optJSONArray("gyms").objects().map { g ->
            Gym(g.getString("id"), g.getString("name"), g.optJSONArray("exerciseIds").strings().toSet())
        }
        val activeGymId = if (root.has("activeGym")) root.getString("activeGym") else null
        return AppData(categories, workouts, history, tracking, collapsed, gyms, activeGymId, quick)
    }

    private fun workoutJson(w: Workout) = JSONObject().apply {
        put("id", w.id)
        put("name", w.name)
        put("exerciseIds", JSONArray(w.exerciseIds))
        w.lastDoneEpochDay?.let { put("lastDone", it) }
    }

    private fun workoutFrom(w: JSONObject) = Workout(
        id = w.getString("id"),
        name = w.getString("name"),
        exerciseIds = w.optJSONArray("exerciseIds").strings(),
        lastDoneEpochDay = if (w.has("lastDone")) w.getLong("lastDone") else null,
    )

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

    private fun JSONArray?.strings(): List<String> =
        if (this == null) emptyList() else (0 until length()).map { getString(it) }

    private fun JSONArray?.arrays(): List<JSONArray> =
        if (this == null) emptyList() else (0 until length()).map { getJSONArray(it) }
}
