package com.sina.mbook

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.service.notification.NotificationListenerService

object Keeper {
    fun soft(c: Context) {
        try {
            NotificationListenerService.requestRebind(ComponentName(c, NotifListener::class.java))
        } catch (e: Exception) {
        }
    }

    fun hard(c: Context) {
        try {
            val cn = ComponentName(c, NotifListener::class.java)
            val pm = c.packageManager
            pm.setComponentEnabledSetting(cn, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
            pm.setComponentEnabledSetting(cn, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        } catch (e: Exception) {
        }
        soft(c)
    }

    fun schedule(c: Context) {
        try {
            val js = c.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
            if (js.getPendingJob(77) == null) {
                js.schedule(JobInfo.Builder(77, ComponentName(c, KeepJob::class.java)).setPeriodic(15 * 60 * 1000L).setPersisted(true).build())
            }
        } catch (e: Exception) {
        }
    }
}

class KeepJob : JobService() {
    override fun onStartJob(p: JobParameters?): Boolean {
        Keeper.soft(this)
        return false
    }

    override fun onStopJob(p: JobParameters?): Boolean = false
}
