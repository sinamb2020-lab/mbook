package com.sina.mbook

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class NotesWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) = update(c, m, ids)

    companion object {
        fun update(c: Context, m: AppWidgetManager, ids: IntArray) {
            val txt = c.getSharedPreferences("m", 0).getString("nw", "") ?: ""
            val fl = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val open = PendingIntent.getActivity(c, 4, Intent(c, MainActivity::class.java).putExtra("tab", "notes"), fl)
            val add = PendingIntent.getActivity(c, 3, Intent(c, MainActivity::class.java).putExtra("note", true), fl)
            for (id in ids) {
                val v = RemoteViews(c.packageName, R.layout.widget_notes)
                v.setTextViewText(R.id.lines, if (txt.isBlank()) "یادداشتی نیست. + را بزن." else txt)
                v.setOnClickPendingIntent(R.id.root, open)
                v.setOnClickPendingIntent(R.id.add, add)
                m.updateAppWidget(id, v)
            }
        }
    }
}
