package com.gharkahisab.app

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gharkahisab.app.automation.ReminderScheduler
import com.gharkahisab.app.data.backup.BackupManager
import com.gharkahisab.app.data.backup.BackupResult
import com.gharkahisab.app.data.db.DailyLogEntity
import com.gharkahisab.app.data.db.RateHistoryEntity
import com.gharkahisab.app.data.db.ServiceEntity
import com.gharkahisab.app.data.db.ServicePauseEntity
import com.gharkahisab.app.data.db.SettledCycleEntity
import com.gharkahisab.app.data.prefs.UserPrefs
import com.gharkahisab.app.domain.calc.BillingEngine
import com.gharkahisab.app.domain.model.BillingCycleType
import com.gharkahisab.app.domain.model.CycleCalculation
import com.gharkahisab.app.domain.model.DeductionBasis
import com.gharkahisab.app.domain.model.DeviceTier
import com.gharkahisab.app.domain.model.HouseholdTemplates
import com.gharkahisab.app.domain.model.LogStatus
import com.gharkahisab.app.domain.model.PaymentMode
import com.gharkahisab.app.domain.model.ServiceEngine
import com.gharkahisab.app.domain.model.ThemeMode
import com.gharkahisab.app.export.ProofPhotoStore
import com.gharkahisab.app.export.TicketReceiptExporter
import com.gharkahisab.app.i18n.HisabStrings
import com.gharkahisab.app.i18n.Strings
import com.gharkahisab.app.motion.DeviceCapabilities
import com.gharkahisab.app.motion.DeviceTierDetector
import com.gharkahisab.app.motion.HapticSoundManager
import com.gharkahisab.app.motion.MotionSettings
import com.gharkahisab.app.motion.TactileEvent
import com.gharkahisab.app.widget.GharKaHisabWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

data class UndoBanner(
    val id: Long = System.currentTimeMillis(),
    val message: String,
    val undoAction: (suspend () -> Unit)? = null
)

data class HisabUiState(
    val ready: Boolean = false,
    val prefs: UserPrefs = UserPrefs(),
    val strings: HisabStrings = Strings.En,
    val services: List<ServiceEntity> = emptyList(),
    val rates: List<RateHistoryEntity> = emptyList(),
    val pauses: List<ServicePauseEntity> = emptyList(),
    val logs: List<DailyLogEntity> = emptyList(),
    val settledCycles: List<SettledCycleEntity> = emptyList(),
    val deviceCaps: DeviceCapabilities = DeviceCapabilities(DeviceTier.STANDARD_LOW, 0f, 4, false, 60f),
    val motionSettings: MotionSettings = MotionSettings(),
    val todayIso: String = LocalDate.now().toString()
) {
    fun calcForService(service: ServiceEntity, endDateIso: String = todayIso): CycleCalculation {
        val safeEnd = if (endDateIso < service.activeCycleStartDate) service.activeCycleStartDate else endDateIso
        return BillingEngine.calculateCycle(
            service = service,
            startDate = service.activeCycleStartDate,
            endDate = safeEnd,
            logs = logs,
            rates = rates,
            carryForwardIn = service.carryForwardAmount
        )
    }

    fun runningTotal(endDateIso: String = todayIso): Double =
        BillingEngine.round2(services.sumOf { calcForService(it, endDateIso).totalDue })

    fun logFor(serviceId: String, dateIso: String): DailyLogEntity? =
        logs.firstOrNull { it.serviceId == serviceId && it.logDate == dateIso }

    fun currentRateFor(service: ServiceEntity, dateIso: String = todayIso): Double =
        BillingEngine.resolveRate(service, dateIso, rates)

    fun pendingCountToday(): Int {
        val today = LocalDate.parse(todayIso)
        return services.count { svc ->
            val engine = runCatching { ServiceEngine.valueOf(svc.engine) }.getOrDefault(ServiceEngine.QUANTITY)
            engine != ServiceEngine.ON_DEMAND &&
                BillingEngine.isScheduledDate(svc, today) &&
                !BillingEngine.isDatePaused(svc.id, todayIso, pauses, prefs.holidayMode) &&
                logFor(svc.id, todayIso) == null
        }
    }

    fun settledTotalForMonth(yearMonthPrefix: String): Double =
        BillingEngine.round2(
            settledCycles
                .filter { it.endDate.startsWith(yearMonthPrefix) }
                .sumOf { it.amountPaid }
        )
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as GharKaHisabApplication
    private val dao = app.database.dao()
    private val prefsManager = app.preferences
    val haptics = HapticSoundManager(application)
    val deviceCaps: DeviceCapabilities = DeviceTierDetector.detect(application)

    private val _undoBanner = MutableStateFlow<UndoBanner?>(null)
    val undoBanner: StateFlow<UndoBanner?> = _undoBanner.asStateFlow()
    private var toastJob: Job? = null

    private val _todayIso = MutableStateFlow(LocalDate.now().toString())

    private val coreDbFlow = combine(
        dao.observeActiveServices(),
        dao.observeAllRates(),
        dao.observePauses(),
        dao.observeAllLogs(),
        dao.observeSettledCycles()
    ) { services, rates, pauses, logs, cycles ->
        DbSnapshot(services, rates, pauses, logs, cycles)
    }

    val uiState: StateFlow<HisabUiState> = combine(
        coreDbFlow,
        prefsManager.prefsFlow,
        _todayIso
    ) { db, prefs, today ->
        haptics.hapticsEnabled = prefs.hapticsEnabled
        haptics.soundsEnabled = prefs.soundsEnabled
        val isFlagship = deviceCaps.tier == DeviceTier.FLAGSHIP
        val blurOn = prefs.blurUserOverride ?: isFlagship
        val motion = MotionSettings(
            deviceTier = deviceCaps.tier,
            blurEnabled = blurOn,
            springEnabled = isFlagship || blurOn
        )
        HisabUiState(
            ready = true,
            prefs = prefs,
            strings = Strings.forCode(prefs.languageCode),
            services = db.services,
            rates = db.rates,
            pauses = db.pauses,
            logs = db.logs,
            settledCycles = db.cycles,
            deviceCaps = deviceCaps,
            motionSettings = motion,
            todayIso = today
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HisabUiState(deviceCaps = deviceCaps)
    )

    private data class DbSnapshot(
        val services: List<ServiceEntity>,
        val rates: List<RateHistoryEntity>,
        val pauses: List<ServicePauseEntity>,
        val logs: List<DailyLogEntity>,
        val cycles: List<SettledCycleEntity>
    )

    fun refreshTodayAndCatchUp() {
        _todayIso.value = LocalDate.now().toString()
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                ReminderScheduler.runCatchUp(app)
                GharKaHisabWidget.refreshAll(app)
            }
        }
    }

    fun showToast(message: String, undoAction: (suspend () -> Unit)? = null) {
        toastJob?.cancel()
        _undoBanner.value = UndoBanner(message = message, undoAction = undoAction)
        toastJob = viewModelScope.launch {
            delay(4000L)
            _undoBanner.value = null
        }
    }

    fun triggerUndo() {
        val current = _undoBanner.value ?: return
        toastJob?.cancel()
        _undoBanner.value = null
        val action = current.undoAction ?: return
        haptics.trigger(TactileEvent.TICK)
        viewModelScope.launch(Dispatchers.IO) {
            action()
            GharKaHisabWidget.refreshAll(app)
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _undoBanner.value = null
    }

    fun setLanguage(code: String) {
        haptics.trigger(TactileEvent.DETENT)
        viewModelScope.launch { prefsManager.setLanguage(code) }
    }

    fun setTheme(mode: ThemeMode) {
        haptics.trigger(TactileEvent.DETENT)
        viewModelScope.launch { prefsManager.setTheme(mode) }
    }

    fun setMonthlyBudget(amount: Float) {
        haptics.trigger(TactileEvent.TICK)
        viewModelScope.launch { prefsManager.setMonthlyBudget(amount) }
    }

    fun setAppLock(enabled: Boolean) {
        haptics.trigger(TactileEvent.TICK)
        viewModelScope.launch { prefsManager.setAppLock(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setHaptics(enabled) }
        if (enabled) {
            haptics.hapticsEnabled = true
            haptics.trigger(TactileEvent.TICK)
        }
    }

    fun setSoundsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setSounds(enabled) }
        if (enabled) {
            haptics.soundsEnabled = true
            haptics.trigger(TactileEvent.TICK)
        }
    }

    fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        haptics.trigger(TactileEvent.TICK)
        viewModelScope.launch {
            prefsManager.setReminder(enabled, hour, minute)
            ReminderScheduler.schedule(app, enabled, hour, minute)
        }
    }

    /**
     * Returns true if caller should show the matte performance warning popup before enabling blur.
     */
    fun shouldWarnBeforeEnablingBlur(targetEnabled: Boolean): Boolean {
        if (!targetEnabled) return false
        val state = uiState.value
        return state.deviceCaps.tier == DeviceTier.STANDARD_LOW && !state.prefs.blurWarningAccepted
    }

    fun setBlurEnabled(enabled: Boolean, warningAccepted: Boolean = false) {
        haptics.trigger(if (enabled) TactileEvent.TICK else TactileEvent.DETENT)
        viewModelScope.launch {
            prefsManager.setBlurOverride(enabled, warningAccepted)
        }
    }

    fun completeOnboarding(
        languageCode: String,
        householdName: String,
        defaultCycle: BillingCycleType,
        selectedTemplateKeys: Set<String>
    ) {
        haptics.trigger(TactileEvent.SETTLED)
        viewModelScope.launch(Dispatchers.IO) {
            val today = LocalDate.now()
            val cycleStart = today.toString()
            val existing = dao.getAllServicesOnce()
            if (existing.isEmpty() && selectedTemplateKeys.isNotEmpty()) {
                val chosen = HouseholdTemplates.all.filter { it.key in selectedTemplateKeys }
                chosen.forEachIndexed { idx, tpl ->
                    val id = "svc_${tpl.key}"
                    val displayName = if (languageCode == "hi") tpl.nameHi else tpl.nameEn
                    dao.upsertService(
                        ServiceEntity(
                            id = id,
                            name = displayName,
                            subtitle = tpl.subtitle,
                            iconKey = tpl.key,
                            engine = tpl.engine.name,
                            billingCycleType = defaultCycle.name,
                            defaultQty = tpl.defaultQty,
                            unitLabel = tpl.unitLabel,
                            alternateDays = tpl.alternateDays,
                            freeLeavesPerMonth = tpl.freeLeaves,
                            activeCycleStartDate = cycleStart,
                            pinnedToWidget = idx == 0,
                            sortOrder = idx
                        )
                    )
                    dao.insertRate(
                        RateHistoryEntity(
                            serviceId = id,
                            effectiveFrom = "2020-01-01",
                            rate = 0.0
                        )
                    )
                }
            }
            prefsManager.setLanguage(languageCode)
            prefsManager.setHouseholdName(householdName.ifBlank { "My Home" })
            prefsManager.setDefaultCycle(defaultCycle)
            prefsManager.setOnboardingDone(true)
            GharKaHisabWidget.refreshAll(app)
        }
    }

    fun toggleHolidayMode() {
        val current = uiState.value.prefs.holidayMode
        val next = !current
        haptics.trigger(if (next) TactileEvent.DOUBLE_TAP else TactileEvent.TICK)
        viewModelScope.launch(Dispatchers.IO) {
            prefsManager.setHolidayMode(next)
            val today = LocalDate.now().toString()
            if (next) {
                val services = dao.getActiveServicesOnce()
                val backupLogs = services.mapNotNull { dao.getLog(it.id, today) }
                services.forEach { svc ->
                    val existing = dao.getLog(svc.id, today)
                    if (existing?.settledCycleId == null) {
                        val engine = runCatching { ServiceEngine.valueOf(svc.engine) }.getOrDefault(ServiceEngine.QUANTITY)
                        if (engine != ServiceEngine.ON_DEMAND) {
                            dao.upsertLog(
                                DailyLogEntity(
                                    id = existing?.id ?: 0L,
                                    serviceId = svc.id,
                                    logDate = today,
                                    status = LogStatus.HOLIDAY.name,
                                    quantity = 0.0,
                                    reasonTag = "Holiday",
                                    isAutoLogged = false
                                )
                            )
                        }
                    }
                }
                showToast("Holiday Mode ON — today paused") {
                    prefsManager.setHolidayMode(false)
                    services.forEach { svc ->
                        val prev = backupLogs.firstOrNull { it.serviceId == svc.id }
                        if (prev != null) dao.upsertLog(prev) else dao.deleteOpenLog(svc.id, today)
                    }
                }
            } else {
                showToast("Holiday Mode OFF")
            }
            GharKaHisabWidget.refreshAll(app)
        }
    }

    fun markLogStatus(
        serviceId: String,
        dateIso: String,
        status: LogStatus,
        quantity: Double? = null,
        reasonTag: String = "",
        note: String = "",
        proofUri: Uri? = null,
        rateOverride: Double? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val svc = dao.getServiceById(serviceId) ?: return@launch
            val existing = dao.getLog(serviceId, dateIso)
            if (existing?.settledCycleId != null) {
                showToast("Locked inside settled receipt")
                haptics.trigger(TactileEvent.WARNING)
                return@launch
            }
            val savedPhoto = if (proofUri != null) {
                ProofPhotoStore.saveFromUri(app, proofUri) ?: existing?.proofPhotoPath
            } else {
                existing?.proofPhotoPath
            }
            val finalQty = when (status) {
                LogStatus.DELIVERED -> (quantity ?: existing?.quantity?.takeIf { it > 0 } ?: svc.defaultQty).coerceAtLeast(0.1)
                else -> 0.0
            }
            dao.upsertLog(
                DailyLogEntity(
                    id = existing?.id ?: 0L,
                    serviceId = serviceId,
                    logDate = dateIso,
                    status = status.name,
                    quantity = finalQty,
                    unitRateSnapshot = rateOverride ?: existing?.unitRateSnapshot,
                    reasonTag = reasonTag.ifBlank { if (status == LogStatus.DELIVERED) "" else existing?.reasonTag.orEmpty() },
                    note = note,
                    proofPhotoPath = savedPhoto,
                    isAutoLogged = false,
                    updatedAt = System.currentTimeMillis()
                )
            )
            haptics.trigger(if (status == LogStatus.DELIVERED) TactileEvent.TICK else TactileEvent.DOUBLE_TAP)
            GharKaHisabWidget.refreshAll(app)

            val label = when (status) {
                LogStatus.DELIVERED -> "${svc.name}: ${BillingEngine.fmtQtyWithUnit(finalQty, svc.unitLabel)} marked"
                LogStatus.MISSED -> "${svc.name}: Missed"
                LogStatus.HOLIDAY -> "${svc.name}: Holiday"
                LogStatus.SKIPPED -> "${svc.name}: Skipped"
            }
            showToast(label) {
                if (existing != null) {
                    dao.upsertLog(existing)
                } else {
                    dao.deleteOpenLog(serviceId, dateIso)
                }
            }
        }
    }

    fun deleteOpenLog(serviceId: String, dateIso: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = dao.getLog(serviceId, dateIso) ?: return@launch
            if (existing.settledCycleId != null) {
                haptics.trigger(TactileEvent.WARNING)
                showToast("Locked inside settled receipt")
                return@launch
            }
            dao.deleteOpenLog(serviceId, dateIso)
            haptics.trigger(TactileEvent.DOUBLE_TAP)
            GharKaHisabWidget.refreshAll(app)
            showToast("Entry cleared") { dao.upsertLog(existing) }
        }
    }

    fun markAllDoneToday() {
        val today = LocalDate.now().toString()
        val todayDate = LocalDate.now()
        viewModelScope.launch(Dispatchers.IO) {
            val services = dao.getActiveServicesOnce()
            val pauses = dao.getAllPausesOnce()
            val holiday = prefsManager.snapshot().holidayMode
            val insertedIds = mutableListOf<String>()
            for (svc in services) {
                val engine = runCatching { ServiceEngine.valueOf(svc.engine) }.getOrDefault(ServiceEngine.QUANTITY)
                if (engine == ServiceEngine.ON_DEMAND) continue
                if (!BillingEngine.isScheduledDate(svc, todayDate)) continue
                if (BillingEngine.isDatePaused(svc.id, today, pauses, holiday)) continue
                val existing = dao.getLog(svc.id, today)
                if (existing == null) {
                    dao.upsertLog(
                        DailyLogEntity(
                            serviceId = svc.id,
                            logDate = today,
                            status = LogStatus.DELIVERED.name,
                            quantity = svc.defaultQty,
                            isAutoLogged = false
                        )
                    )
                    insertedIds += svc.id
                }
            }
            if (insertedIds.isEmpty()) {
                haptics.trigger(TactileEvent.DETENT)
                showToast("Everything scheduled is already marked")
            } else {
                haptics.trigger(TactileEvent.SETTLED)
                GharKaHisabWidget.refreshAll(app)
                showToast("${insertedIds.size} service(s) marked Done") {
                    insertedIds.forEach { dao.deleteOpenLog(it, today) }
                }
            }
        }
    }

    fun settleCycle(
        serviceId: String,
        settlementDay: LocalDate,
        includeToday: Boolean,
        amountPaid: Double,
        paymentMode: PaymentMode,
        customMode: String,
        paymentNote: String,
        proofUri: Uri?
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val svc = dao.getServiceById(serviceId) ?: return@launch
            val (endDate, nextStart) = BillingEngine.settlementDates(settlementDay, includeToday)
            val safeEnd = if (endDate < svc.activeCycleStartDate) svc.activeCycleStartDate else endDate
            val safeNext = if (safeEnd == svc.activeCycleStartDate && endDate < svc.activeCycleStartDate) {
                LocalDate.parse(safeEnd).plusDays(1).toString()
            } else nextStart

            val logs = dao.getLogsInRange(svc.id, svc.activeCycleStartDate, safeEnd)
            val rates = dao.getRatesForServiceOnce(svc.id)
            val calc = BillingEngine.calculateCycle(svc, svc.activeCycleStartDate, safeEnd, logs, rates, svc.carryForwardAmount)
            val carryOut = BillingEngine.round2(calc.totalDue - amountPaid)
            val proofPath = if (proofUri != null) ProofPhotoStore.saveFromUri(app, proofUri) else null
            val cycleId = "cyc_${UUID.randomUUID().toString().take(10)}"

            val settled = SettledCycleEntity(
                id = cycleId,
                serviceId = svc.id,
                startDate = svc.activeCycleStartDate,
                endDate = safeEnd,
                totalCalculated = calc.totalDue,
                carryForwardIn = svc.carryForwardAmount,
                amountPaid = BillingEngine.round2(amountPaid),
                carryForwardOut = carryOut,
                paymentMode = paymentMode.name,
                customPaymentMode = if (paymentMode == PaymentMode.OTHERS) customMode.trim() else "",
                paymentNote = paymentNote.trim(),
                proofPhotoPath = proofPath,
                rateSplitSummary = BillingEngine.formatSplitSummary(calc, svc.unitLabel),
                dayCountDelivered = calc.deliveredCount,
                dayCountMissed = calc.missedCount
            )
            dao.insertSettledCycle(settled)
            dao.lockLogsForCycle(svc.id, svc.activeCycleStartDate, safeEnd, cycleId)
            dao.updateCycleAnchor(svc.id, safeNext, carryOut)
            haptics.trigger(TactileEvent.SETTLED)
            GharKaHisabWidget.refreshAll(app)

            val carryMsg = when {
                carryOut > 0 -> " (₹${BillingEngine.fmtNum(carryOut)} due carried forward)"
                carryOut < 0 -> " (₹${BillingEngine.fmtNum(-carryOut)} advance credit)"
                else -> ""
            }
            showToast("${svc.name} settled through $safeEnd$carryMsg")
        }
    }

    fun reopenLastCycle(serviceId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val latest = dao.getLatestSettledCycle(serviceId) ?: return@launch
            dao.unlockLogsForCycle(latest.id)
            dao.updateCycleAnchor(serviceId, latest.startDate, latest.carryForwardIn)
            dao.deleteSettledCycle(latest.id)
            haptics.trigger(TactileEvent.WARNING)
            GharKaHisabWidget.refreshAll(app)
            showToast("Reopened cycle ${latest.startDate} → ${latest.endDate}")
        }
    }

    fun saveService(
        existingId: String?,
        name: String,
        subtitle: String,
        iconKey: String,
        engine: ServiceEngine,
        billingCycleType: BillingCycleType,
        customCycleDay: Int,
        defaultQty: Double,
        unitLabel: String,
        rate: Double,
        rateEffectiveFrom: String,
        scheduleMask: Int,
        alternateDays: Boolean,
        freeLeavesPerMonth: Int,
        deductionBasis: DeductionBasis,
        weekendRateOverride: Double?,
        vendorName: String,
        vendorPhone: String,
        pinnedToWidget: Boolean
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val isNew = existingId == null
            val id = existingId ?: "svc_${UUID.randomUUID().toString().take(8)}"
            val prev = if (!isNew) dao.getServiceById(id) else null
            val activeStart = prev?.activeCycleStartDate ?: LocalDate.now().toString()
            val sortOrder = prev?.sortOrder ?: dao.getAllServicesOnce().size

            dao.upsertService(
                ServiceEntity(
                    id = id,
                    name = cleanName,
                    subtitle = subtitle.trim(),
                    iconKey = iconKey,
                    engine = engine.name,
                    billingCycleType = billingCycleType.name,
                    customCycleDay = customCycleDay.coerceIn(1, 28),
                    defaultQty = defaultQty.coerceAtLeast(0.1),
                    unitLabel = unitLabel.trim().ifBlank { "unit" },
                    scheduleMask = scheduleMask.coerceIn(1, 127),
                    alternateDays = alternateDays,
                    freeLeavesPerMonth = freeLeavesPerMonth.coerceAtLeast(0),
                    deductionBasis = deductionBasis.name,
                    weekendRateOverride = weekendRateOverride?.takeIf { it > 0 },
                    vendorName = vendorName.trim(),
                    vendorPhone = vendorPhone.trim(),
                    activeCycleStartDate = activeStart,
                    carryForwardAmount = prev?.carryForwardAmount ?: 0.0,
                    pinnedToWidget = pinnedToWidget,
                    isArchived = false,
                    sortOrder = sortOrder,
                    createdAt = prev?.createdAt ?: System.currentTimeMillis()
                )
            )
            if (isNew) {
                dao.insertRate(RateHistoryEntity(serviceId = id, effectiveFrom = "2020-01-01", rate = rate.coerceAtLeast(0.0)))
            } else if (rate >= 0.0) {
                val effDate = rateEffectiveFrom.ifBlank { LocalDate.now().toString() }
                val latestRate = dao.getRatesForServiceOnce(id).filter { it.effectiveFrom <= effDate }.maxByOrNull { it.effectiveFrom }?.rate
                if (latestRate == null || kotlin.math.abs(latestRate - rate) > 0.001) {
                    dao.insertRate(RateHistoryEntity(serviceId = id, effectiveFrom = effDate, rate = rate))
                }
            }
            ReminderScheduler.runCatchUp(app)
            GharKaHisabWidget.refreshAll(app)
            haptics.trigger(TactileEvent.SETTLED)
            showToast(if (isNew) "$cleanName added" else "$cleanName updated")
        }
    }

    fun addRateHistory(serviceId: String, effectiveFrom: String, rate: Double) {
        if (rate < 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertRate(RateHistoryEntity(serviceId = serviceId, effectiveFrom = effectiveFrom, rate = rate))
            haptics.trigger(TactileEvent.TICK)
            showToast("Rate ₹${BillingEngine.fmtNum(rate)} from $effectiveFrom saved")
        }
    }

    fun deleteRateHistory(rateId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteRate(rateId)
            haptics.trigger(TactileEvent.DETENT)
        }
    }

    fun addPause(serviceId: String, startDate: String, endDate: String, reason: String) {
        val safeEnd = if (endDate < startDate) startDate else endDate
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPause(ServicePauseEntity(serviceId = serviceId, startDate = startDate, endDate = safeEnd, reason = reason.trim()))
            ReminderScheduler.runCatchUp(app)
            haptics.trigger(TactileEvent.TICK)
            showToast("Pause added ($startDate → $safeEnd)")
        }
    }

    fun deletePause(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deletePause(id)
            haptics.trigger(TactileEvent.DETENT)
        }
    }

    fun archiveService(serviceId: String, archived: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.setArchived(serviceId, archived)
            GharKaHisabWidget.refreshAll(app)
            haptics.trigger(TactileEvent.DOUBLE_TAP)
            showToast(if (archived) "Service archived" else "Service restored")
        }
    }

    fun togglePinToWidget(serviceId: String, pinned: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (pinned) {
                dao.getActiveServicesOnce().forEach {
                    if (it.pinnedToWidget && it.id != serviceId) dao.setPinnedToWidget(it.id, false)
                }
            }
            dao.setPinnedToWidget(serviceId, pinned)
            GharKaHisabWidget.refreshAll(app)
            haptics.trigger(TactileEvent.TICK)
        }
    }

    fun shareTicketPdf(service: ServiceEntity) {
        viewModelScope.launch {
            val state = uiState.value
            val cycles = state.settledCycles.filter { it.serviceId == service.id }
            val calc = state.calcForService(service)
            val ok = TicketReceiptExporter.exportAndSharePdf(app, state.prefs.householdName, service, cycles, calc)
            haptics.trigger(if (ok) TactileEvent.SETTLED else TactileEvent.WARNING)
            if (!ok) showToast("Could not export PDF")
        }
    }

    fun saveTicketPng(service: ServiceEntity) {
        viewModelScope.launch {
            val state = uiState.value
            val cycles = state.settledCycles.filter { it.serviceId == service.id }
            val calc = state.calcForService(service)
            val ok = TicketReceiptExporter.saveReceiptPngToGallery(app, state.prefs.householdName, service, cycles, calc)
            haptics.trigger(if (ok) TactileEvent.SETTLED else TactileEvent.WARNING)
            showToast(if (ok) "Saved PNG to Pictures/GharKaHisab" else "Could not save PNG")
        }
    }

    fun exportBackupJson() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val json = BackupManager.serialize(
                    services = dao.getAllServicesOnce(),
                    rates = dao.getAllRatesOnce(),
                    pauses = dao.getAllPausesOnce(),
                    logs = dao.getAllLogsOnce(),
                    cycles = dao.getAllSettledCyclesOnce(),
                    prefs = prefsManager.snapshot()
                )
                withContext(Dispatchers.Main) {
                    TicketReceiptExporter.shareBackupJson(app, json)
                }
                haptics.trigger(TactileEvent.SETTLED)
            }.onFailure {
                haptics.trigger(TactileEvent.WARNING)
                showToast("Backup export failed")
            }
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val raw = runCatching {
                app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.getOrDefault("")
            when (val res = BackupManager.parseAndValidate(raw)) {
                is BackupResult.Error -> {
                    haptics.trigger(TactileEvent.WARNING)
                    showToast(res.reason)
                }
                is BackupResult.Success -> {
                    val b = res.bundle
                    dao.deleteAllLogs()
                    dao.deleteAllSettledCycles()
                    dao.deleteAllPauses()
                    dao.deleteAllRates()
                    dao.deleteAllServices()
                    b.services.forEach { dao.upsertService(it) }
                    b.rates.forEach { dao.insertRate(it) }
                    b.pauses.forEach { dao.insertPause(it) }
                    b.logs.forEach { dao.upsertLog(it) }
                    b.cycles.forEach { dao.insertSettledCycle(it) }
                    prefsManager.setHouseholdName(b.householdName)
                    prefsManager.setLanguage(b.languageCode)
                    prefsManager.setMonthlyBudget(b.monthlyBudget)
                    prefsManager.setTheme(b.themeMode)
                    prefsManager.setDefaultCycle(b.defaultCycle)
                    prefsManager.setOnboardingDone(true)
                    GharKaHisabWidget.refreshAll(app)
                    haptics.trigger(TactileEvent.SETTLED)
                    showToast("Restored ${b.services.size} service(s), ${b.logs.size} log(s)")
                }
            }
        }
    }

    fun resetAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteAllLogs()
            dao.deleteAllSettledCycles()
            dao.deleteAllPauses()
            dao.deleteAllRates()
            dao.deleteAllServices()
            prefsManager.setHolidayMode(false)
            prefsManager.setOnboardingDone(false)
            GharKaHisabWidget.refreshAll(app)
            haptics.trigger(TactileEvent.WARNING)
        }
    }
}
