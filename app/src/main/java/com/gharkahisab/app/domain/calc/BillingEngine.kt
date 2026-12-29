package com.gharkahisab.app.domain.calc

import com.gharkahisab.app.data.db.DailyLogEntity
import com.gharkahisab.app.data.db.RateHistoryEntity
import com.gharkahisab.app.data.db.ServiceEntity
import com.gharkahisab.app.data.db.ServicePauseEntity
import com.gharkahisab.app.domain.model.CycleCalculation
import com.gharkahisab.app.domain.model.DeductionBasis
import com.gharkahisab.app.domain.model.LogStatus
import com.gharkahisab.app.domain.model.RateSplitLine
import com.gharkahisab.app.domain.model.ServiceEngine
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Pure Kotlin reusable billing & catch-up calculation engines (unit-testable with zero Android deps).
 */
object BillingEngine {
    const val GLOBAL_PAUSE_ID = "__GLOBAL__"

    fun resolveRate(
        service: ServiceEntity,
        dateIso: String,
        rates: List<RateHistoryEntity>,
        logSnapshotRate: Double? = null
    ): Double {
        if (logSnapshotRate != null && logSnapshotRate >= 0.0) return logSnapshotRate
        val parsed = runCatching { LocalDate.parse(dateIso) }.getOrNull()
        if (parsed != null && parsed.dayOfWeek == DayOfWeek.SUNDAY && service.weekendRateOverride != null) {
            return service.weekendRateOverride
        }
        val effective = rates
            .filter { it.serviceId == service.id && it.effectiveFrom <= dateIso }
            .maxByOrNull { it.effectiveFrom }
        if (effective != null) return effective.rate
        return rates.firstOrNull { it.serviceId == service.id }?.rate ?: 0.0
    }

    fun calculateCycle(
        service: ServiceEntity,
        startDate: String,
        endDate: String,
        logs: List<DailyLogEntity>,
        rates: List<RateHistoryEntity>,
        carryForwardIn: Double = service.carryForwardAmount
    ): CycleCalculation {
        val relevant = logs
            .filter { it.serviceId == service.id && it.logDate >= startDate && it.logDate <= endDate }
            .sortedBy { it.logDate }

        val deliveredLogs = relevant.filter { it.status == LogStatus.DELIVERED.name }
        val missedCount = relevant.count { it.status == LogStatus.MISSED.name }
        val holidayCount = relevant.count { it.status == LogStatus.HOLIDAY.name }

        val engine = runCatching { ServiceEngine.valueOf(service.engine) }.getOrDefault(ServiceEngine.QUANTITY)
        val splits = mutableListOf<RateSplitLine>()
        var subtotal = 0.0
        var totalQty = 0.0
        var extraLeaves = 0

        when (engine) {
            ServiceEngine.QUANTITY, ServiceEngine.ON_DEMAND -> {
                val grouped = linkedMapOf<Double, MutableList<Pair<String, Double>>>()
                for (log in deliveredLogs) {
                    val rate = resolveRate(service, log.logDate, rates, log.unitRateSnapshot)
                    val qty = log.quantity.coerceAtLeast(0.0)
                    subtotal += qty * rate
                    totalQty += qty
                    grouped.getOrPut(rate) { mutableListOf() }.add(log.logDate to qty)
                }
                for ((rate, entries) in grouped) {
                    val sumQty = entries.sumOf { it.second }
                    val from = entries.minOf { it.first }
                    val to = entries.maxOf { it.first }
                    splits += RateSplitLine(
                        fromDate = from,
                        toDate = to,
                        qtyOrDays = round2(sumQty),
                        rate = round2(rate),
                        amount = round2(sumQty * rate)
                    )
                }
            }

            ServiceEngine.MONTHLY -> {
                val baseSalary = resolveRate(service, endDate, rates)
                extraLeaves = max(0, missedCount - service.freeLeavesPerMonth.coerceAtLeast(0))
                val refDate = runCatching { LocalDate.parse(endDate) }.getOrDefault(LocalDate.now())
                val basis = runCatching { DeductionBasis.valueOf(service.deductionBasis) }.getOrDefault(DeductionBasis.CALENDAR_DAYS)
                val divisor = if (basis == DeductionBasis.FIXED_30) 30.0 else refDate.lengthOfMonth().toDouble()
                val perDay = if (divisor > 0.0) baseSalary / divisor else 0.0
                val deduction = extraLeaves * perDay
                subtotal = max(0.0, baseSalary - deduction)
                totalQty = deliveredLogs.size.toDouble()
                if (baseSalary > 0.0) {
                    splits += RateSplitLine(
                        fromDate = startDate,
                        toDate = endDate,
                        qtyOrDays = 1.0,
                        rate = round2(baseSalary),
                        amount = round2(baseSalary)
                    )
                    if (extraLeaves > 0) {
                        splits += RateSplitLine(
                            fromDate = startDate,
                            toDate = endDate,
                            qtyOrDays = extraLeaves.toDouble(),
                            rate = -round2(perDay),
                            amount = -round2(deduction)
                        )
                    }
                }
            }
        }

        val cleanSub = round2(subtotal)
        val cleanCarry = round2(carryForwardIn)
        val totalDue = round2(cleanSub + cleanCarry)
        return CycleCalculation(
            serviceId = service.id,
            startDate = startDate,
            endDate = endDate,
            subtotal = cleanSub,
            carryForwardIn = cleanCarry,
            totalDue = totalDue,
            deliveredCount = deliveredLogs.size,
            missedCount = missedCount,
            holidayCount = holidayCount,
            totalQty = round2(totalQty),
            extraLeavesDeducted = extraLeaves,
            rateSplits = splits
        )
    }

    fun formatSplitSummary(calc: CycleCalculation, unit: String): String {
        if (calc.rateSplits.isEmpty()) return "No billable entries yet"
        if (calc.rateSplits.all { it.rate == 0.0 }) return "Rate not set yet — edit service to add price"
        return calc.rateSplits.joinToString(" · ") { line ->
            val range = if (line.fromDate == line.toDate) line.fromDate.takeLast(2)
            else "${line.fromDate.takeLast(2)}–${line.toDate.takeLast(2)}"
            if (line.rate < 0) {
                "${line.qtyOrDays.toInt()} extra leave(s): -₹${fmtNum(-line.amount)}"
            } else {
                "$range: ${fmtQtyWithUnit(line.qtyOrDays, unit)} × ₹${fmtNum(line.rate)} = ₹${fmtNum(line.amount)}"
            }
        }
    }

    /**
     * Formats quantity clearly for UI (e.g., 0.5 L -> "500 mL", 0.25 L -> "250 mL", 1.0 L -> "1 L", 2.0 copy -> "2 copy").
     */
    fun fmtQtyWithUnit(qty: Double, unit: String): String {
        return if (unit == "L" && qty > 0.0 && qty < 1.0) {
            "${(qty * 1000.0).roundToInt()} mL"
        } else {
            "${fmtQty(qty)} $unit"
        }
    }

    /**
     * Checks whether a given date is scheduled for auto-logging on the service.
     */
    fun isScheduledDate(service: ServiceEntity, date: LocalDate): Boolean {
        val engine = runCatching { ServiceEngine.valueOf(service.engine) }.getOrDefault(ServiceEngine.QUANTITY)
        if (engine == ServiceEngine.ON_DEMAND) return false

        val dayBit = 1 shl (date.dayOfWeek.value - 1) // Mon=0..Sun=6
        if ((service.scheduleMask and dayBit) == 0) return false

        if (service.alternateDays) {
            val anchor = runCatching { LocalDate.parse(service.activeCycleStartDate) }.getOrDefault(date)
            val diff = ChronoUnit.DAYS.between(anchor, date)
            if (Math.floorMod(diff, 2L) != 0L) return false
        }
        return true
    }

    fun isDatePaused(serviceId: String, dateIso: String, pauses: List<ServicePauseEntity>, globalHoliday: Boolean): Boolean {
        if (globalHoliday) return true
        return pauses.any { p ->
            (p.serviceId == GLOBAL_PAUSE_ID || p.serviceId == serviceId) &&
                dateIso >= p.startDate && dateIso <= p.endDate
        }
    }

    /**
     * Pure idempotent backfill list: returns ONLY missing DailyLogEntities strictly before today
     * starting from activeCycleStartDate (capped at 31 days back).
     * Never silently pre-fills today so a new user always begins at a clean ₹0 ledger!
     */
    fun computeMissingAutoLogs(
        services: List<ServiceEntity>,
        existingLogs: List<DailyLogEntity>,
        pauses: List<ServicePauseEntity>,
        globalHoliday: Boolean,
        today: LocalDate = LocalDate.now()
    ): List<DailyLogEntity> {
        val existingKeys = existingLogs.map { "${it.serviceId}|${it.logDate}" }.toHashSet()
        val toInsert = mutableListOf<DailyLogEntity>()
        val earliestCap = today.minusDays(31)

        for (svc in services) {
            if (svc.isArchived) continue
            val engine = runCatching { ServiceEngine.valueOf(svc.engine) }.getOrDefault(ServiceEngine.QUANTITY)
            if (engine == ServiceEngine.ON_DEMAND) continue

            val cycleStart = runCatching { LocalDate.parse(svc.activeCycleStartDate) }.getOrDefault(today)
            var cursor = if (cycleStart.isBefore(earliestCap)) earliestCap else cycleStart
            while (cursor.isBefore(today)) {
                val iso = cursor.toString()
                val key = "${svc.id}|$iso"
                if (key !in existingKeys) {
                    val paused = isDatePaused(svc.id, iso, pauses, globalHoliday)
                    if (paused) {
                        toInsert += DailyLogEntity(
                            serviceId = svc.id,
                            logDate = iso,
                            status = LogStatus.HOLIDAY.name,
                            quantity = 0.0,
                            isAutoLogged = true
                        )
                    } else if (isScheduledDate(svc, cursor)) {
                        toInsert += DailyLogEntity(
                            serviceId = svc.id,
                            logDate = iso,
                            status = LogStatus.DELIVERED.name,
                            quantity = svc.defaultQty,
                            isAutoLogged = true
                        )
                    }
                }
                cursor = cursor.plusDays(1)
            }
        }
        return toInsert
    }

    /**
     * Computes settlement cutoff date and next cycle start date.
     */
    fun settlementDates(settlementDay: LocalDate, includeToday: Boolean): Pair<String, String> {
        val endDate = if (includeToday) settlementDay else settlementDay.minusDays(1)
        val nextStart = endDate.plusDays(1)
        return endDate.toString() to nextStart.toString()
    }

    fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0
    fun fmtNum(value: Double): String = if (value % 1.0 == 0.0) value.toLong().toString() else String.format(java.util.Locale.US, "%.2f", value)
    fun fmtQty(value: Double): String {
        if (value % 1.0 == 0.0) return value.toLong().toString()
        val s = String.format(java.util.Locale.US, "%.2f", value)
        return s.trimEnd('0').trimEnd('.')
    }
}
