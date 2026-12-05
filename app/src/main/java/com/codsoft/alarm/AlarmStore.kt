package com.codsoft.alarm

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class AlarmStore(context: Context) {
    private val prefs = context.getSharedPreferences("alarms", Context.MODE_PRIVATE)

    fun all(): List<Alarm> {
        val a = JSONArray(prefs.getString("list", "[]"))
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Alarm(o.getInt("id"), o.getInt("hour"), o.getInt("minute"), o.getString("tone"), o.getBoolean("enabled"),
                o.optString("name"), o.optBoolean("daily"))
        }.sortedBy { it.hour * 60 + it.minute }
    }

    fun find(id: Int) = all().firstOrNull { it.id == id }

    fun nextId(): Int = (all().maxOfOrNull { it.id } ?: 0) + 1

    fun upsert(alarm: Alarm) = write(all().filter { it.id != alarm.id } + alarm)

    fun delete(id: Int) = write(all().filter { it.id != id })

    private fun write(list: List<Alarm>) {
        val a = JSONArray()
        list.forEach {
            a.put(JSONObject().put("id", it.id).put("hour", it.hour).put("minute", it.minute)
                .put("tone", it.tone).put("enabled", it.enabled)
                .put("name", it.name).put("daily", it.daily))
        }
        prefs.edit().putString("list", a.toString()).apply()
    }
}
