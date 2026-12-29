package com.gharkahisab.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.gharkahisab.app.MainActivity
import com.gharkahisab.app.R
import com.gharkahisab.app.data.db.DailyLogEntity
import com.gharkahisab.app.data.db.GharKaHisabDatabase
import com.gharkahisab.app.data.prefs.PreferencesManager
import com.gharkahisab.app.domain.calc.BillingEngine
import com.gharkahisab.app.domain.model.LogStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class GharKaHisabWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                appWidgetIds.forEach { id -> updateOne(context, mgr, id) }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action != ACTION_DONE && action != ACTION_MISSED) return
        val svcId = intent.getStringExtra(EXTRA_SERVICE_ID) ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = GharKaHisabDatabase.get(context).dao()
                val svc = dao.getServiceById(svcId) ?: return@launch
                val today = LocalDate.now().toString()
                val existing = dao.getLog(svcId, today)
                if (existing?.settledCycleId == null) {
                    val status = if (action == ACTION_DONE) LogStatus.DELIVERED else LogStatus.MISSED
                    dao.upsertLog(
                        DailyLogEntity(
                            id = existing?.id ?: 0L,
                            serviceId = svcId,
                            logDate = today,
                            status = status.name,
                            quantity = if (status == LogStatus.DELIVERED) svc.defaultQty else 0.0,
                            isAutoLogged = false
                        )
                    )
                }
                refreshAll(context)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_DONE = "com.gharkahisab.app.WIDGET_MARK_DONE"
        const val ACTION_MISSED = "com.gharkahisab.app.WIDGET_MARK_MISSED"
        const val EXTRA_SERVICE_ID = "service_id"

        fun refreshAll(context: Context) {
            CoroutineScope(Dispatchers.IO).launch {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, GharKaHisabWidget::class.java))
                ids.forEach { updateOne(context, mgr, it) }
            }
        }

        private suspend fun updateOne(context: Context, mgr: AppWidgetManager, widgetId: Int) {
            val dao = GharKaHisabDatabase.get(context).dao()
            val prefs = PreferencesManager(context).snapshot()
            val services = dao.getActiveServicesOnce()
            val logs = dao.getAllLogsOnce()
            val rates = dao.getAllRatesOnce()
            val today = LocalDate.now().toString()

            val total = services.sumOf { svc ->
                BillingEngine.calculateCycle(svc, svc.activeCycleStartDate, today, logs, rates).totalDue
            }
            val pendingCount = services.count { svc ->
                svc.engine != com.gharkahisab.app.domain.model.ServiceEngine.ON_DEMAND.name &&
                    logs.none { it.serviceId == svc.id && it.logDate == today }
            }
            val featured = services.firstOrNull { it.pinnedToWidget } ?: services.firstOrNull()

            val rv = RemoteViews(context.packageName, R.layout.widget_layout)
            rv.setTextViewText(R.id.widget_title, prefs.householdName)
            rv.setTextViewText(R.id.widget_total, "₹${BillingEngine.fmtNum(total)}")
            rv.setTextViewText(R.id.widget_pending, "$pendingCount left")

            val openIntent = PendingIntent.getActivity(
                context, 10, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            rv.setOnClickPendingIntent(R.id.widget_root, openIntent)

            if (featured != null) {
                rv.setTextViewText(R.id.widget_svc_1_name, "${featured.name} (${BillingEngine.fmtQtyWithUnit(featured.defaultQty, featured.unitLabel)})")
                val donePi = PendingIntent.getBroadcast(
                    context, 11,
                    Intent(context, GharKaHisabWidget::class.java).apply {
                        action = ACTION_DONE; putExtra(EXTRA_SERVICE_ID, featured.id)
                    },
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                val missPi = PendingIntent.getBroadcast(
                    context, 12,
                    Intent(context, GharKaHisabWidget::class.java).apply {
                        action = ACTION_MISSED; putExtra(EXTRA_SERVICE_ID, featured.id)
                    },
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                rv.setOnClickPendingIntent(R.id.widget_svc_1_done, donePi)
                rv.setOnClickPendingIntent(R.id.widget_svc_1_miss, missPi)
            }
            mgr.updateAppWidget(widgetId, rv)
        }
    }
}
