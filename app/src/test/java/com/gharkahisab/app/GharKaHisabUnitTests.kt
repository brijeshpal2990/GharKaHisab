package com.gharkahisab.app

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
import com.gharkahisab.app.domain.model.DeductionBasis
import com.gharkahisab.app.domain.model.LogStatus
import com.gharkahisab.app.domain.model.ServiceEngine
import com.gharkahisab.app.domain.model.ThemeMode
import com.gharkahisab.app.i18n.Strings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GharKaHisabUnitTests {

    private fun milkService(start: String = "2026-12-01", carry: Double = 0.0) = ServiceEntity(
        id = "milk",
        name = "Milk",
        engine = ServiceEngine.QUANTITY.name,
        billingCycleType = BillingCycleType.ON_PAYMENT.name,
        defaultQty = 1.0,
        unitLabel = "L",
        activeCycleStartDate = start,
        carryForwardAmount = carry
    )

    @Test
    fun quantityMidCycleRateSplit_isExact() {
        val svc = milkService()
        val rates = listOf(
            RateHistoryEntity(serviceId = "milk", effectiveFrom = "2026-12-01", rate = 60.0),
            RateHistoryEntity(serviceId = "milk", effectiveFrom = "2026-12-15", rate = 64.0)
        )
        val logs = (1..23).map { d ->
            val iso = "2026-12-%02d".format(d)
            DailyLogEntity(serviceId = "milk", logDate = iso, status = LogStatus.DELIVERED.name, quantity = 1.0)
        }
        val calc = BillingEngine.calculateCycle(svc, "2026-12-01", "2026-12-23", logs, rates)
        assertEquals(23, calc.deliveredCount)
        assertEquals(23.0, calc.totalQty, 0.001)
        assertEquals(1416.0, calc.subtotal, 0.001) // 14*60 + 9*64 = 840 + 576
        assertEquals(2, calc.rateSplits.size)
        assertEquals(840.0, calc.rateSplits[0].amount, 0.001)
        assertEquals(576.0, calc.rateSplits[1].amount, 0.001)
    }

    @Test
    fun monthlyFreeLeavesAndDeductionBasis_workProperly() {
        val maidCal = ServiceEntity(
            id = "maid",
            name = "Maid",
            engine = ServiceEngine.MONTHLY.name,
            freeLeavesPerMonth = 2,
            deductionBasis = DeductionBasis.CALENDAR_DAYS.name,
            activeCycleStartDate = "2026-11-01" // Nov has 30 days
        )
        val rates = listOf(RateHistoryEntity(serviceId = "maid", effectiveFrom = "2026-01-01", rate = 4500.0))
        val logs = listOf(
            DailyLogEntity(serviceId = "maid", logDate = "2026-11-05", status = LogStatus.MISSED.name, quantity = 0.0),
            DailyLogEntity(serviceId = "maid", logDate = "2026-11-12", status = LogStatus.MISSED.name, quantity = 0.0),
            DailyLogEntity(serviceId = "maid", logDate = "2026-11-19", status = LogStatus.MISSED.name, quantity = 0.0),
            DailyLogEntity(serviceId = "maid", logDate = "2026-11-26", status = LogStatus.MISSED.name, quantity = 0.0)
        )
        val calc = BillingEngine.calculateCycle(maidCal, "2026-11-01", "2026-11-30", logs, rates)
        assertEquals(2, calc.extraLeavesDeducted) // 4 missed - 2 free = 2 extra
        assertEquals(4200.0, calc.subtotal, 0.01) // 4500 - 2 * (4500/30)
    }

    @Test
    fun monthlyFixed30Deduction_uses30DaysEvenInDecember() {
        val driver = ServiceEntity(
            id = "drv",
            name = "Driver",
            engine = ServiceEngine.MONTHLY.name,
            freeLeavesPerMonth = 1,
            deductionBasis = DeductionBasis.FIXED_30.name,
            activeCycleStartDate = "2026-12-01"
        )
        val rates = listOf(RateHistoryEntity(serviceId = "drv", effectiveFrom = "2026-01-01", rate = 9000.0))
        val logs = listOf(
            DailyLogEntity(serviceId = "drv", logDate = "2026-12-03", status = LogStatus.MISSED.name, quantity = 0.0),
            DailyLogEntity(serviceId = "drv", logDate = "2026-12-04", status = LogStatus.MISSED.name, quantity = 0.0)
        )
        val calc = BillingEngine.calculateCycle(driver, "2026-12-01", "2026-12-31", logs, rates)
        assertEquals(1, calc.extraLeavesDeducted)
        assertEquals(8700.0, calc.subtotal, 0.01) // 9000 - (9000/30)
    }

    @Test
    fun onDemand_neverAutoLoggedAndCountsManualEntriesOnly() {
        val iron = ServiceEntity(
            id = "iron",
            name = "Laundry",
            engine = ServiceEngine.ON_DEMAND.name,
            unitLabel = "pc",
            activeCycleStartDate = "2026-12-01"
        )
        val missing = BillingEngine.computeMissingAutoLogs(
            services = listOf(iron),
            existingLogs = emptyList(),
            pauses = emptyList(),
            globalHoliday = false,
            today = LocalDate.of(2026, 12, 10)
        )
        assertTrue(missing.isEmpty())

        val rates = listOf(RateHistoryEntity(serviceId = "iron", effectiveFrom = "2026-01-01", rate = 12.0))
        val logs = listOf(
            DailyLogEntity(serviceId = "iron", logDate = "2026-12-05", status = LogStatus.DELIVERED.name, quantity = 8.0)
        )
        val calc = BillingEngine.calculateCycle(iron, "2026-12-01", "2026-12-10", logs, rates)
        assertEquals(96.0, calc.subtotal, 0.01)
    }

    @Test
    fun weekdayMaskAndAlternateDays_filterScheduleCorrectly() {
        val monWedFri = ServiceEntity(
            id = "mwf",
            name = "Water",
            engine = ServiceEngine.QUANTITY.name,
            scheduleMask = (1 shl 0) or (1 shl 2) or (1 shl 4), // Mon, Wed, Fri
            activeCycleStartDate = "2026-12-07" // Monday
        )
        assertTrue(BillingEngine.isScheduledDate(monWedFri, LocalDate.of(2026, 12, 7)))  // Mon
        assertFalse(BillingEngine.isScheduledDate(monWedFri, LocalDate.of(2026, 12, 8))) // Tue
        assertTrue(BillingEngine.isScheduledDate(monWedFri, LocalDate.of(2026, 12, 9)))  // Wed

        val alt = ServiceEntity(
            id = "alt",
            name = "Jar",
            engine = ServiceEngine.QUANTITY.name,
            alternateDays = true,
            activeCycleStartDate = "2026-12-01"
        )
        assertTrue(BillingEngine.isScheduledDate(alt, LocalDate.of(2026, 12, 1)))
        assertFalse(BillingEngine.isScheduledDate(alt, LocalDate.of(2026, 12, 2)))
        assertTrue(BillingEngine.isScheduledDate(alt, LocalDate.of(2026, 12, 3)))
    }

    @Test
    fun settlementDates_respectIncludeTodayCutoff() {
        val day = LocalDate.of(2026, 12, 23)
        val (endIncl, nextIncl) = BillingEngine.settlementDates(day, includeToday = true)
        assertEquals("2026-12-23", endIncl)
        assertEquals("2026-12-24", nextIncl)

        val (endExcl, nextExcl) = BillingEngine.settlementDates(day, includeToday = false)
        assertEquals("2026-12-22", endExcl)
        assertEquals("2026-12-23", nextExcl)
    }

    @Test
    fun carryForwardPartialAndAdvance_mathIsAccurate() {
        val svcWithDue = milkService(carry = 200.0)
        val rates = listOf(RateHistoryEntity(serviceId = "milk", effectiveFrom = "2026-01-01", rate = 60.0))
        val logs = listOf(DailyLogEntity(serviceId = "milk", logDate = "2026-12-01", status = LogStatus.DELIVERED.name, quantity = 2.0))
        val calcDue = BillingEngine.calculateCycle(svcWithDue, "2026-12-01", "2026-12-01", logs, rates)
        assertEquals(320.0, calcDue.totalDue, 0.01)

        val svcWithAdvance = milkService(carry = -100.0)
        val calcAdv = BillingEngine.calculateCycle(svcWithAdvance, "2026-12-01", "2026-12-01", logs, rates)
        assertEquals(20.0, calcAdv.totalDue, 0.01)
    }

    @Test
    fun catchUpAutoLog_isIdempotentAndRespectsHolidayPause() {
        val svc = milkService(start = "2026-12-01")
        val existing = listOf(
            DailyLogEntity(serviceId = "milk", logDate = "2026-12-02", status = LogStatus.MISSED.name, quantity = 0.0)
        )
        val pauses = listOf(
            ServicePauseEntity(serviceId = "milk", startDate = "2026-12-04", endDate = "2026-12-04", reason = "Travel")
        )
        val firstRun = BillingEngine.computeMissingAutoLogs(
            services = listOf(svc),
            existingLogs = existing,
            pauses = pauses,
            globalHoliday = false,
            today = LocalDate.of(2026, 12, 5)
        )
        assertEquals(3, firstRun.size) // Dec 1, 3, 4(HOLIDAY); Dec 2 kept MISSED, Dec 5 left pending for user!
        assertEquals(LogStatus.HOLIDAY.name, firstRun.first { it.logDate == "2026-12-04" }.status)
        assertTrue(firstRun.none { it.logDate == "2026-12-05" })

        val secondRun = BillingEngine.computeMissingAutoLogs(
            services = listOf(svc),
            existingLogs = existing + firstRun,
            pauses = pauses,
            globalHoliday = false,
            today = LocalDate.of(2026, 12, 5)
        )
        assertTrue(secondRun.isEmpty())
    }

    @Test
    fun brandNewServiceStartingToday_hasZeroAutoLogsAndZeroDue() {
        val today = LocalDate.of(2026, 12, 29)
        val freshMilk = milkService(start = today.toString())
        val autoLogs = BillingEngine.computeMissingAutoLogs(
            services = listOf(freshMilk),
            existingLogs = emptyList(),
            pauses = emptyList(),
            globalHoliday = false,
            today = today
        )
        assertTrue(autoLogs.isEmpty())
        val calc = BillingEngine.calculateCycle(freshMilk, today.toString(), today.toString(), emptyList(), emptyList())
        assertEquals(0.0, calc.totalDue, 0.001)
    }

    @Test
    fun serviceUnitRulesAndMlFormatting_areExact() {
        val milkRule = com.gharkahisab.app.domain.model.ServiceUnitRules.forIconKey("milk", ServiceEngine.QUANTITY)
        assertEquals(listOf("L", "mL"), milkRule.unitOptions)
        assertTrue(milkRule.isLiquidLiterMl)

        val newsRule = com.gharkahisab.app.domain.model.ServiceUnitRules.forIconKey("news", ServiceEngine.QUANTITY)
        assertEquals(listOf("copy"), newsRule.unitOptions)
        assertFalse(newsRule.isLiquidLiterMl)

        val maidRule = com.gharkahisab.app.domain.model.ServiceUnitRules.forIconKey("maid", ServiceEngine.MONTHLY)
        assertFalse(maidRule.showQuantity)

        assertEquals("0.25", BillingEngine.fmtQty(0.25))
        assertEquals("0.5", BillingEngine.fmtQty(0.5))
        assertEquals("1", BillingEngine.fmtQty(1.0))
        assertEquals("250 mL", BillingEngine.fmtQtyWithUnit(0.25, "L"))
        assertEquals("500 mL", BillingEngine.fmtQtyWithUnit(0.5, "L"))
        assertEquals("1 L", BillingEngine.fmtQtyWithUnit(1.0, "L"))
        assertEquals("2 copy", BillingEngine.fmtQtyWithUnit(2.0, "copy"))
    }

    @Test
    fun backupRoundTripAndCorruptionRejection_succeed() {
        val svc = milkService()
        val rates = listOf(RateHistoryEntity(serviceId = "milk", effectiveFrom = "2026-01-01", rate = 64.0))
        val logs = listOf(DailyLogEntity(serviceId = "milk", logDate = "2026-12-01", status = LogStatus.DELIVERED.name, quantity = 1.5))
        val cycles = listOf(
            SettledCycleEntity(
                id = "c1", serviceId = "milk", startDate = "2026-11-01", endDate = "2026-11-23",
                totalCalculated = 1400.0, amountPaid = 1400.0, paymentMode = "UPI"
            )
        )
        val prefs = UserPrefs(householdName = "Sharma House", languageCode = "hi", monthlyBudget = 9500f, themeMode = ThemeMode.DARK)

        val json = BackupManager.serialize(listOf(svc), rates, emptyList(), logs, cycles, prefs)
        val parsed = BackupManager.parseAndValidate(json)
        assertTrue(parsed is BackupResult.Success)
        val b = (parsed as BackupResult.Success).bundle
        assertEquals("Sharma House", b.householdName)
        assertEquals("hi", b.languageCode)
        assertEquals(1, b.services.size)
        assertEquals(1, b.logs.size)
        assertEquals(1, b.cycles.size)

        assertTrue(BackupManager.parseAndValidate("not json at all") is BackupResult.Error)
        assertTrue(BackupManager.parseAndValidate("{\"format\":\"wrong\",\"schemaVersion\":1}") is BackupResult.Error)
        assertTrue(BackupManager.parseAndValidate("") is BackupResult.Error)
    }

    @Test
    fun all10Languages_areDefinedAndNonBlank() {
        assertEquals(10, Strings.supportedLanguages.size)
        Strings.supportedLanguages.forEach { opt ->
            val dict = Strings.forCode(opt.code)
            assertTrue("appName blank for ${opt.code}", dict.appName.isNotBlank())
            assertTrue("tabToday blank for ${opt.code}", dict.tabToday.isNotBlank())
            assertTrue("chooseLanguage blank for ${opt.code}", dict.chooseLanguage.isNotBlank())
            assertTrue("warningBody blank for ${opt.code}", dict.warningBody.isNotBlank())
        }
    }
}
