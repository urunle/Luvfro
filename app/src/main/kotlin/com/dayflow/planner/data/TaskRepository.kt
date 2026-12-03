package com.dayflow.planner.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

class TaskRepository(context: Context) {
    private val preferences = context.getSharedPreferences("dayflow_local_data", Context.MODE_PRIVATE)

    fun load(today: LocalDate): List<PlannerTask> {
        val raw = preferences.getString(KEY_TASKS, null) ?: return PlannerTask.demoTasks(today)
        return runCatching {
            val json = JSONArray(raw)
            buildList {
                for (index in 0 until json.length()) {
                    val item = json.optJSONObject(index) ?: continue
                    add(
                        PlannerTask(
                            id = item.optString("id"),
                            date = item.optString("date"),
                            title = item.optString("title"),
                            startMinutes = item.optInt("startMinutes"),
                            durationMinutes = item.optInt("durationMinutes", 30),
                            location = item.optString("location"),
                            equipment = item.optString("equipment"),
                            accentIndex = item.optInt("accentIndex")
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun save(tasks: List<PlannerTask>) {
        val json = JSONArray()
        tasks.forEach { task ->
            json.put(
                JSONObject()
                    .put("id", task.id)
                    .put("date", task.date)
                    .put("title", task.title)
                    .put("startMinutes", task.startMinutes)
                    .put("durationMinutes", task.durationMinutes)
                    .put("location", task.location)
                    .put("equipment", task.equipment)
                    .put("accentIndex", task.accentIndex)
            )
        }
        preferences.edit().putString(KEY_TASKS, json.toString()).apply()
    }

    private companion object {
        const val KEY_TASKS = "tasks_json"
    }
}
