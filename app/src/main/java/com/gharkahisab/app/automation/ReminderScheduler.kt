package com.gharkahisab.app.automation

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.gharkahisab.app.MainActivity
import com.gharkahisab.app.R
import com.gharkahisab.app.data.db.DailyLogEntity
import com.gharkahisab.app.data.db.GharKaHisabDatabase
import com.gharkahisab.app.data.prefs.PreferencesManager
import com.gharkahisab.app.domain.calc.BillingEngine
import com.gharkahisab.app.domain.model.LogStatus
import com.gharkahisab.app.widget.GharKaHisabWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    private const val WORK_NAME = "gharkahisab_daily_reminder"
    const val CHANNEL_ID = "gharkahisab_daily"
    const val ACTION_MARK_DONE = "com.gharkahisab.app.NOTIF_DONE"
    const val ACTION_MARK_MISSED = "com.gharkahisab.app.NOTIF_MISSED"
    const val EXTRA_SERVICE_ID = "service_id"
    const val EXTRA_DATE = "date"

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ch = NotificationChannel(CHANNEL_ID, "Daily Hisab Reminder", NotificationManager.IMPORTANCE_DEFAULT)
        nm.createNotificationChannel(ch)
    }

    fun schedule(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_NAME)
            return
        }
        val now = LocalDateTime.now()
        var target = LocalDateTime.of(now.toLocalDate(), LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
        if (!target.isAfter(now)) target = target.plusDays(1)
        val delayMin = Duration.between(now, target).toMinutes().coerceAtLeast(1L)

        val req = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayMin, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    suspend fun runCatchUp(context: Context) {
        val db = GharKaHisabDatabase.get(context).dao()
        val prefs = PreferencesManager(context).snapshot()
        val missing = BillingEngine.computeMissingAutoLogs(
            services = db.getActiveServicesOnce(),
            existingLogs = db.getAllLogsOnce(),
            pauses = db.getAllPausesOnce(),
            globalHoliday = prefs.holidayMode,
            today = LocalDate.now()
        )
        missing.forEach { db.insertLogIgnore(it) }
    }
}

class DailyReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        return runCatching {
            ReminderScheduler.runCatchUp(applicationContext)
            val dao = GharKaHisabDatabase.get(applicationContext).dao()
            val first = dao.getActiveServicesOnce().firstOrNull() ?: return Result.success()
            val today = LocalDate.now().toString()
            ReminderScheduler.ensureChannel(applicationContext)

            val openIntent = PendingIntent.getActivity(
                applicationContext, 0,
                Intent(applicationContext, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val missedIntent = PendingIntent.getBroadcast(
                applicationContext, 1,
                Intent(applicationContext, NotificationActionReceiver::class.java).apply {
                    action = ReminderScheduler.ACTION_MARK_MISSED
                    putExtra(ReminderScheduler.EXTRA_SERVICE_ID, first.id)
                    putExtra(ReminderScheduler.EXTRA_DATE, today)
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val doneIntent = PendingIntent.getBroadcast(
                applicationContext, 2,
                Intent(applicationContext, NotificationActionReceiver::class.java).apply {
                    action = ReminderScheduler.ACTION_MARK_DONE
                    putExtra(ReminderScheduler.EXTRA_SERVICE_ID, first.id)
                    putExtra(ReminderScheduler.EXTRA_DATE, today)
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val notif = NotificationCompat.Builder(applicationContext, ReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("${first.name} — $today")
                .setContentText("Auto-logged. Tap Not Taken if skipped today.")
                .setContentIntent(openIntent)
                .setAutoCancel(true)
                .addAction(0, "Not Taken", missedIntent)
                .addAction(0, "Delivered", doneIntent)
                .build()

            val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(1001, notif)
            GharKaHisabWidget.refreshAll(applicationContext)
            Result.success()
        }.getOrElse { Result.success() }
    }
}

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val svcId = intent.getStringExtra(ReminderScheduler.EXTRA_SERVICE_ID) ?: return
        val date = intent.getStringExtra(ReminderScheduler.EXTRA_DATE) ?: return
        val status = if (intent.action == ReminderScheduler.ACTION_MARK_MISSED) LogStatus.MISSED else LogStatus.DELIVERED
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = GharKaHisabDatabase.get(context).dao()
                val svc = dao.getServiceById(svcId) ?: return@launch
                val existing = dao.getLog(svcId, date)
                if (existing?.settledCycleId != null) return@launch // never touch locked cycle!
                dao.upsertLog(
                    DailyLogEntity(
                        id = existing?.id ?: 0L,
                        serviceId = svcId,
                        logDate = date,
                        status = status.name,
                        quantity = if (status == LogStatus.DELIVERED) (existing?.quantity?.takeIf { it > 0.0 } ?: svc.defaultQty) else 0.0,
                        isAutoLogged = false
                    )
                )
                GharKaHisabWidget.refreshAll(context)
            } finally {
                pending.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesManager(context).snapshot()
                ReminderScheduler.schedule(context, prefs.reminderEnabled, prefs.reminderHour, prefs.reminderMinute)
                ReminderScheduler.runCatchUp(context)
            } finally {
                pending.finish()
            }
        }
    }
}
