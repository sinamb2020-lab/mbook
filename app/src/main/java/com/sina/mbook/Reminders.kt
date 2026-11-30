package com.sina.mbook

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import org.json.JSONArray

object Reminders {
    private fun pending(c: Context, id: String, title: String, text: String): PendingIntent {
        val i = Intent(c, ReminderReceiver::class.java).putExtra("id", id).putExtra("title", title).putExtra("text", text)
        return PendingIntent.getBroadcast(c, id.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun apply(c: Context, json: String) {
        try {
            val p = c.getSharedPreferences("m", 0)
            val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val old = JSONArray(p.getString("rem_ids", "[]") ?: "[]")
            for (i in 0 until old.length()) am.cancel(pending(c, old.getString(i), "", ""))
            val arr = JSONArray(json)
            val ids = JSONArray()
            val now = System.currentTimeMillis()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val t = o.getLong("t")
                if (t > now) {
                    val id = o.getString("id")
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pending(c, id, o.optString("title"), o.optString("text")))
                    ids.put(id)
                }
            }
            p.edit().putString("rem_ids", ids.toString()).putString("rem_json", json).apply()
        } catch (e: Exception) {
        }
    }
}
