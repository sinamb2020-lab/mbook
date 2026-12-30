package com.sina.mbook

import android.app.Notification
import android.content.ComponentName
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import org.json.JSONArray
import org.json.JSONObject

class NotifListener : NotificationListenerService() {
    companion object {
        val LOCK = Any()
    }

    private fun label(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) {
        pkg
    }

    override fun onListenerConnected() {
        getSharedPreferences("m", 0).edit().putBoolean("conn", true).apply()
    }

    override fun onListenerDisconnected() {
        getSharedPreferences("m", 0).edit().putBoolean("conn", false).apply()
        try {
            requestRebind(ComponentName(this, NotifListener::class.java))
        } catch (e: Exception) {
        }
    }

    private fun textOf(n: Notification): String {
        val ex = n.extras
        var t = (ex.getCharSequence("android.bigText") ?: ex.getCharSequence("android.text"))?.toString() ?: ""
        if (t.isBlank()) {
            val lines = ex.getCharSequenceArray("android.textLines")
            if (lines != null) t = lines.joinToString("\n")
        }
        if (t.isBlank()) {
            @Suppress("DEPRECATION")
            val ms = ex.getParcelableArray("android.messages")
            if (ms != null) t = ms.mapNotNull { (it as? Bundle)?.getCharSequence("text")?.toString() }.joinToString("\n")
        }
        if (t.isBlank()) t = n.tickerText?.toString() ?: ""
        return t
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        try {
            val pkg = sbn.packageName
            if (pkg == packageName) return
            val p = getSharedPreferences("m", 0)
            val title = sbn.notification.extras.getCharSequence("android.title")?.toString() ?: ""
            val text = textOf(sbn.notification)
            val now = System.currentTimeMillis()
            var newId: String? = null
            synchronized(LOCK) {
                val seen = JSONObject(p.getString("seen", "{}") ?: "{}")
                if (!seen.has(pkg)) {
                    if (seen.length() > 40) seen.remove(seen.keys().next())
                    seen.put(pkg, label(pkg))
                }
                val ed = p.edit().putString("seen", seen.toString()).putInt("cnt_all", p.getInt("cnt_all", 0) + 1).putLong("last_any", now)
                val allowed = p.getStringSet("allowed", emptySet()) ?: emptySet()
                if (pkg in allowed) {
                    ed.putInt("cnt_ok", p.getInt("cnt_ok", 0) + 1).putLong("last_ok", now)
                    if (text.isNotBlank() || title.isNotBlank()) {
                        val full = if (text.isBlank()) title else text
                        val rc = JSONArray(p.getString("recent", "[]") ?: "[]")
                        rc.put(JSONObject().put("t", now).put("title", title).put("text", full))
                        val rc2 = JSONArray()
                        val st = if (rc.length() > 6) rc.length() - 6 else 0
                        for (q in st until rc.length()) rc2.put(rc.get(q))
                        ed.putString("recent", rc2.toString())
                        val arr = JSONArray(p.getString("pending", "[]") ?: "[]")
                        var dup = false
                        val from = if (arr.length() > 5) arr.length() - 5 else 0
                        for (i in from until arr.length()) {
                            val o = arr.getJSONObject(i)
                            if (o.getString("pkg") == pkg && o.getString("text") == full && o.getString("title") == title && now - o.getLong("t") < 20000) dup = true
                        }
                        if (!dup) {
                            val id = now.toString() + "-" + pkg
                            arr.put(JSONObject().put("id", id).put("pkg", pkg).put("title", title).put("text", full).put("t", now))
                            val out = JSONArray()
                            val s2 = if (arr.length() > 100) arr.length() - 100 else 0
                            for (i in s2 until arr.length()) out.put(arr.get(i))
                            ed.putString("pending", out.toString())
                            newId = id
                        }
                    }
                }
                ed.apply()
            }
            val nid = newId
            if (nid != null) Alerts.bank(this, nid, title, text)
        } catch (e: Exception) {
        }
    }
}
