package com.gharkahisab.app.data.backup

import com.gharkahisab.app.data.db.DailyLogEntity
import com.gharkahisab.app.data.db.RateHistoryEntity
import com.gharkahisab.app.data.db.ServiceEntity
import com.gharkahisab.app.data.db.ServicePauseEntity
import com.gharkahisab.app.data.db.SettledCycleEntity
import com.gharkahisab.app.data.prefs.UserPrefs
import com.gharkahisab.app.domain.model.BillingCycleType
import com.gharkahisab.app.domain.model.ThemeMode
import org.json.JSONArray
import org.json.JSONObject

data class HisabBackupBundle(
    val services: List<ServiceEntity>,
    val rates: List<RateHistoryEntity>,
    val pauses: List<ServicePauseEntity>,
    val logs: List<DailyLogEntity>,
    val cycles: List<SettledCycleEntity>,
    val householdName: String,
    val languageCode: String,
    val monthlyBudget: Float,
    val themeMode: ThemeMode,
    val defaultCycle: BillingCycleType
)

sealed class BackupResult {
    data class Success(val bundle: HisabBackupBundle) : BackupResult()
    data class Error(val reason: String) : BackupResult()
}

object BackupManager {
    private const val FORMAT = "gharkahisab_backup"
    private const val VERSION = 1

    fun serialize(
        services: List<ServiceEntity>,
        rates: List<RateHistoryEntity>,
        pauses: List<ServicePauseEntity>,
        logs: List<DailyLogEntity>,
        cycles: List<SettledCycleEntity>,
        prefs: UserPrefs,
        now: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("schemaVersion", VERSION)
        root.put("exportedAt", now)

        root.put("settings", JSONObject().apply {
            put("householdName", prefs.householdName)
            put("languageCode", prefs.languageCode)
            put("monthlyBudget", prefs.monthlyBudget.toDouble())
            put("themeMode", prefs.themeMode.name)
            put("defaultCycle", prefs.defaultCycleType.name)
        })

        val svcArr = JSONArray()
        services.forEach { s ->
            svcArr.put(JSONObject().apply {
                put("id", s.id); put("name", s.name); put("subtitle", s.subtitle)
                put("iconKey", s.iconKey); put("engine", s.engine)
                put("billingCycleType", s.billingCycleType); put("customCycleDay", s.customCycleDay)
                put("defaultQty", s.defaultQty); put("unitLabel", s.unitLabel)
                put("scheduleMask", s.scheduleMask); put("alternateDays", s.alternateDays)
                put("freeLeavesPerMonth", s.freeLeavesPerMonth); put("deductionBasis", s.deductionBasis)
                if (s.weekendRateOverride != null) put("weekendRateOverride", s.weekendRateOverride)
                put("vendorName", s.vendorName); put("vendorPhone", s.vendorPhone)
                put("activeCycleStartDate", s.activeCycleStartDate); put("carryForwardAmount", s.carryForwardAmount)
                put("pinnedToWidget", s.pinnedToWidget); put("isArchived", s.isArchived)
                put("sortOrder", s.sortOrder); put("createdAt", s.createdAt)
            })
        }
        root.put("services", svcArr)

        val rateArr = JSONArray()
        rates.forEach { r ->
            rateArr.put(JSONObject().apply {
                put("serviceId", r.serviceId); put("effectiveFrom", r.effectiveFrom); put("rate", r.rate)
            })
        }
        root.put("rates", rateArr)

        val pauseArr = JSONArray()
        pauses.forEach { p ->
            pauseArr.put(JSONObject().apply {
                put("serviceId", p.serviceId); put("startDate", p.startDate); put("endDate", p.endDate); put("reason", p.reason)
            })
        }
        root.put("pauses", pauseArr)

        val logArr = JSONArray()
        logs.forEach { l ->
            logArr.put(JSONObject().apply {
                put("serviceId", l.serviceId); put("logDate", l.logDate); put("status", l.status)
                put("quantity", l.quantity)
                if (l.unitRateSnapshot != null) put("unitRateSnapshot", l.unitRateSnapshot)
                put("reasonTag", l.reasonTag); put("note", l.note)
                if (l.settledCycleId != null) put("settledCycleId", l.settledCycleId)
                put("isAutoLogged", l.isAutoLogged); put("updatedAt", l.updatedAt)
            })
        }
        root.put("logs", logArr)

        val cycArr = JSONArray()
        cycles.forEach { c ->
            cycArr.put(JSONObject().apply {
                put("id", c.id); put("serviceId", c.serviceId)
                put("startDate", c.startDate); put("endDate", c.endDate)
                put("totalCalculated", c.totalCalculated); put("carryForwardIn", c.carryForwardIn)
                put("amountPaid", c.amountPaid); put("carryForwardOut", c.carryForwardOut)
                put("paymentMode", c.paymentMode); put("customPaymentMode", c.customPaymentMode)
                put("paymentNote", c.paymentNote); put("rateSplitSummary", c.rateSplitSummary)
                put("dayCountDelivered", c.dayCountDelivered); put("dayCountMissed", c.dayCountMissed)
                put("settledAt", c.settledAt)
            })
        }
        root.put("cycles", cycArr)

        return root.toString(2)
    }

    fun parseAndValidate(raw: String): BackupResult {
        if (raw.isBlank() || raw.length > 10_000_000) return BackupResult.Error("Backup file is empty or too large")
        return runCatching {
            val root = JSONObject(raw)
            if (root.optString("format") != FORMAT) return BackupResult.Error("Not a GharKaHisab backup file")
            val version = root.optInt("schemaVersion", -1)
            if (version != VERSION) return BackupResult.Error("Unsupported backup version: $version")

            val services = mutableListOf<ServiceEntity>()
            val svcArr = root.optJSONArray("services") ?: JSONArray()
            for (i in 0 until svcArr.length()) {
                val o = svcArr.getJSONObject(i)
                services += ServiceEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    subtitle = o.optString("subtitle", ""),
                    iconKey = o.optString("iconKey", "milk"),
                    engine = o.optString("engine", "QUANTITY"),
                    billingCycleType = o.optString("billingCycleType", "ON_PAYMENT"),
                    customCycleDay = o.optInt("customCycleDay", 1).coerceIn(1, 28),
                    defaultQty = o.optDouble("defaultQty", 1.0).coerceAtLeast(0.1),
                    unitLabel = o.optString("unitLabel", "unit"),
                    scheduleMask = o.optInt("scheduleMask", 127),
                    alternateDays = o.optBoolean("alternateDays", false),
                    freeLeavesPerMonth = o.optInt("freeLeavesPerMonth", 0),
                    deductionBasis = o.optString("deductionBasis", "CALENDAR_DAYS"),
                    weekendRateOverride = if (o.has("weekendRateOverride")) o.optDouble("weekendRateOverride") else null,
                    vendorName = o.optString("vendorName", ""),
                    vendorPhone = o.optString("vendorPhone", ""),
                    activeCycleStartDate = o.getString("activeCycleStartDate"),
                    carryForwardAmount = o.optDouble("carryForwardAmount", 0.0),
                    pinnedToWidget = o.optBoolean("pinnedToWidget", false),
                    isArchived = o.optBoolean("isArchived", false),
                    sortOrder = o.optInt("sortOrder", i),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
            val validSvcIds = services.map { it.id }.toSet()

            val rates = mutableListOf<RateHistoryEntity>()
            val rArr = root.optJSONArray("rates") ?: JSONArray()
            for (i in 0 until rArr.length()) {
                val o = rArr.getJSONObject(i)
                val sid = o.getString("serviceId")
                if (sid in validSvcIds) {
                    rates += RateHistoryEntity(serviceId = sid, effectiveFrom = o.getString("effectiveFrom"), rate = o.getDouble("rate"))
                }
            }

            val pauses = mutableListOf<ServicePauseEntity>()
            val pArr = root.optJSONArray("pauses") ?: JSONArray()
            for (i in 0 until pArr.length()) {
                val o = pArr.getJSONObject(i)
                pauses += ServicePauseEntity(
                    serviceId = o.getString("serviceId"),
                    startDate = o.getString("startDate"),
                    endDate = o.getString("endDate"),
                    reason = o.optString("reason", "")
                )
            }

            val logs = mutableListOf<DailyLogEntity>()
            val lArr = root.optJSONArray("logs") ?: JSONArray()
            for (i in 0 until lArr.length()) {
                val o = lArr.getJSONObject(i)
                val sid = o.getString("serviceId")
                if (sid in validSvcIds) {
                    logs += DailyLogEntity(
                        serviceId = sid,
                        logDate = o.getString("logDate"),
                        status = o.getString("status"),
                        quantity = o.optDouble("quantity", 1.0),
                        unitRateSnapshot = if (o.has("unitRateSnapshot")) o.optDouble("unitRateSnapshot") else null,
                        reasonTag = o.optString("reasonTag", ""),
                        note = o.optString("note", ""),
                        settledCycleId = o.optString("settledCycleId", "").takeIf { it.isNotBlank() },
                        isAutoLogged = o.optBoolean("isAutoLogged", false),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                }
            }

            val cycles = mutableListOf<SettledCycleEntity>()
            val cArr = root.optJSONArray("cycles") ?: JSONArray()
            for (i in 0 until cArr.length()) {
                val o = cArr.getJSONObject(i)
                val sid = o.getString("serviceId")
                if (sid in validSvcIds) {
                    cycles += SettledCycleEntity(
                        id = o.getString("id"),
                        serviceId = sid,
                        startDate = o.getString("startDate"),
                        endDate = o.getString("endDate"),
                        totalCalculated = o.getDouble("totalCalculated"),
                        carryForwardIn = o.optDouble("carryForwardIn", 0.0),
                        amountPaid = o.getDouble("amountPaid"),
                        carryForwardOut = o.optDouble("carryForwardOut", 0.0),
                        paymentMode = o.optString("paymentMode", "CASH"),
                        customPaymentMode = o.optString("customPaymentMode", ""),
                        paymentNote = o.optString("paymentNote", ""),
                        rateSplitSummary = o.optString("rateSplitSummary", ""),
                        dayCountDelivered = o.optInt("dayCountDelivered", 0),
                        dayCountMissed = o.optInt("dayCountMissed", 0),
                        settledAt = o.optLong("settledAt", System.currentTimeMillis())
                    )
                }
            }

            val s = root.optJSONObject("settings") ?: JSONObject()
            BackupResult.Success(
                HisabBackupBundle(
                    services = services,
                    rates = rates,
                    pauses = pauses,
                    logs = logs,
                    cycles = cycles,
                    householdName = s.optString("householdName", "My Home"),
                    languageCode = s.optString("languageCode", "en"),
                    monthlyBudget = s.optDouble("monthlyBudget", 8000.0).toFloat().coerceAtLeast(500f),
                    themeMode = runCatching { ThemeMode.valueOf(s.optString("themeMode", "SYSTEM")) }.getOrDefault(ThemeMode.SYSTEM),
                    defaultCycle = runCatching { BillingCycleType.valueOf(s.optString("defaultCycle", "ON_PAYMENT")) }.getOrDefault(BillingCycleType.ON_PAYMENT)
                )
            )
        }.getOrElse { BackupResult.Error("Corrupted backup JSON: ${it.message ?: "invalid"}") }
    }
}
