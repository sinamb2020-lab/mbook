package com.sina.mbook

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import java.text.NumberFormat
import java.util.Locale

object Bank {
    private const val FA = "۰۱۲۳۴۵۶۷۸۹"

    fun norm(s: String): String {
        val sb = StringBuilder()
        for (ch in s) {
            val i = FA.indexOf(ch)
            sb.append(if (i >= 0) ('0' + i) else ch)
        }
        return sb.toString()
    }

    fun isIn(s: String): Boolean = Regex("واریز|دریافت|افزایش موجودی").containsMatchIn(s)

    fun isOut(s: String): Boolean = Regex("برداشت|خرید|پرداخت|کسر|انتقال|کارت به کارت|پایا|ساتنا|پوز").containsMatchIn(s)

    fun amount(raw: String, unit: String): Long? {
        val s = norm(raw)
        if (!isOut(s) || isIn(s)) return null
        var b = s.split(Regex("مانده|موجودی"))[0]
        b = b.replace(Regex("\\d*[*•]+\\d*"), " ")
            .replace(Regex("\\d{4}[- ]\\d{4}[- ]\\d{4}[- ]\\d{4}"), " ")
            .replace(Regex("\\d{2,4}[/:]\\d{1,2}([/:]\\d{1,2})?"), " ")
        val num = "(\\d{1,3}(?:[,٬،]\\d{3})+|\\d{4,11})(?!\\d)"
        val m = Regex("(?:مبلغ|برداشت|خرید|پرداخت|کسر)\\D{0,15}?" + num).find(b)
            ?: Regex(num + "\\s*(?:ریال|تومان)").find(b)
        val v: String = if (m != null) {
            m.groupValues[1]
        } else {
            Regex("(?<!\\d)\\d{1,3}(?:[,٬،]\\d{3})+(?!\\d)|(?<!\\d)\\d{4,11}(?!\\d)").findAll(b)
                .map { it.value }
                .firstOrNull { it.replace(Regex("[,٬،]"), "").toLong() >= 1000 } ?: return null
        }
        var a = v.replace(Regex("[,٬،]"), "").toLong()
        if (unit == "تومان" && !s.contains("تومان")) a /= 10
        return a
    }
}

object Store {
    fun remove(c: Context, id: String) {
        synchronized(NotifListener.LOCK) {
            val p = c.getSharedPreferences("m", 0)
            val a = JSONArray(p.getString("pending", "[]") ?: "[]")
            val o = JSONArray()
            for (i in 0 until a.length()) if (a.getJSONObject(i).getString("id") != id) o.put(a.getJSONObject(i))
            p.edit().putString("pending", o.toString()).apply()
        }
    }
}

object Alerts {
    fun bank(c: Context, id: String, title: String, text: String) {
        val full = Bank.norm("$title $text")
        if (Bank.isIn(full) || !Bank.isOut(full)) return
        val unit = c.getSharedPreferences("m", 0).getString("unit", "تومان") ?: "تومان"
        val a = Bank.amount("$title $text", unit)
        val head = if (a != null) "💳 تراکنش جدید: " + NumberFormat.getInstance(Locale("fa", "IR")).format(a) + " " + unit else "💳 تراکنش بانکی جدید"
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val b: Notification.Builder
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel("bank", "تراکنش‌های بانک", NotificationManager.IMPORTANCE_HIGH))
            b = Notification.Builder(c, "bank")
        } else {
            @Suppress("DEPRECATION")
            b = Notification.Builder(c)
        }
        val fl = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val open = PendingIntent.getActivity(c, id.hashCode(), Intent(c, MainActivity::class.java).putExtra("go", "pending").putExtra("pid", id), fl)
        val dis = PendingIntent.getBroadcast(c, id.hashCode(), Intent(c, DismissReceiver::class.java).putExtra("id", id), fl)
        val body = if (text.isBlank()) title else text
        b.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(head)
            .setContentText("برای ثبت در Mbook لمس کن")
            .setStyle(Notification.BigTextStyle().bigText("برای ثبت در Mbook لمس کن\n\n" + body))
            .setContentIntent(open)
            .setAutoCancel(true)
        @Suppress("DEPRECATION")
        b.addAction(android.R.drawable.ic_menu_close_clear_cancel, "رد", dis)
        nm.notify(id.hashCode(), b.build())
    }
}

class DismissReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.getStringExtra("id") ?: return
        Store.remove(c, id)
        (c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(id.hashCode())
    }
}
