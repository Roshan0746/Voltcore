package com.voltcore.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("voltcore_prefs", Context.MODE_PRIVATE)

    fun saveSessions(list: List<ChargeSession>) {
        val arr = JSONArray()
        list.take(25).forEach { s ->
            val obj = JSONObject()
                .put("id", s.id)
                .put("ts", s.timestampText)
                .put("type", s.chargerType)
                .put("tag", s.tag)
                .put("start", s.startPct)
                .put("end", s.endPct)
                .put("peak", s.peakWatts.toDouble())
                .put("maxMa", s.maxCurrentMa)
                .put("avg", s.avgWatts.toDouble())
                .put("dur", s.durationMin)
                .put("offSamples", s.offScreenSamples)
            arr.put(obj)
        }
        prefs.edit().putString("sessions_json", arr.toString()).apply()
    }

    fun loadSessions(): List<ChargeSession> {
        val raw = prefs.getString("sessions_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ChargeSession(
                    id = o.optLong("id", System.currentTimeMillis() - i * 1000L),
                    timestampText = o.optString("ts"),
                    chargerType = o.optString("type", "Charger"),
                    tag = o.optString("tag", "Untagged"),
                    startPct = o.optInt("start"),
                    endPct = o.optInt("end"),
                    peakWatts = o.optDouble("peak").toFloat(),
                    maxCurrentMa = o.optInt("maxMa", 0),
                    avgWatts = o.optDouble("avg").toFloat(),
                    durationMin = o.optInt("dur"),
                    offScreenSamples = o.optInt("offSamples", 0)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun clear() {
        prefs.edit().remove("sessions_json").apply()
    }
}
