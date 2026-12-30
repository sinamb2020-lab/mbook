package com.sina.mbook

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Keeper.hard(c)
        Keeper.schedule(c)
        val j = c.getSharedPreferences("m", 0).getString("rem_json", null) ?: return
        Reminders.apply(c, j)
    }
}
