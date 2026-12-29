package com.gharkahisab.app.ui.today

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gharkahisab.app.HisabUiState
import com.gharkahisab.app.data.db.DailyLogEntity
import com.gharkahisab.app.data.db.ServiceEntity
import com.gharkahisab.app.domain.calc.BillingEngine
import com.gharkahisab.app.domain.model.LogStatus
import com.gharkahisab.app.domain.model.ServiceEngine
import com.gharkahisab.app.domain.model.ServiceUnitRules
import com.gharkahisab.app.motion.LocalMotionSettings
import com.gharkahisab.app.ui.components.AnimatedSheetSpacer
import com.gharkahisab.app.ui.components.BudgetArcGauge
import com.gharkahisab.app.ui.components.MatteCard
import com.gharkahisab.app.ui.components.MatteChip
import com.gharkahisab.app.ui.components.ServiceGlyph
import com.gharkahisab.app.ui.components.StatusPill
import com.gharkahisab.app.ui.components.WeekDotStrip
import com.gharkahisab.app.ui.theme.LocalMattePalette
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class TodayFilter { ALL, PENDING, QUANTITY, MONTHLY }

@Composable
fun TodayScreen(
    state: HisabUiState,
    onToggleHoliday: () -> Unit,
    onMarkAllDone: () -> Unit,
    onQuickMark: (ServiceEntity, LogStatus) -> Unit,
    onEditServiceLog: (ServiceEntity, DailyLogEntity?) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalMattePalette.current
    val s = state.strings
    val motion = LocalMotionSettings.current
    val listState = rememberLazyListState()
    var filter by remember { mutableStateOf(TodayFilter.ALL) }

    val todayDate = remember(state.todayIso) { LocalDate.parse(state.todayIso) }
    val dateLabel = remember(todayDate) { todayDate.format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy")) }
    val totalDue = state.runningTotal()
    val animatedTotal by animateFloatAsState(totalDue.toFloat(), animationSpec = motion.bouncySpring(), label = "heroTotal")
    val budgetRatio = if (state.prefs.monthlyBudget > 0f) (totalDue / state.prefs.monthlyBudget).toFloat() else 0f
    val monthSettled = state.settledTotalForMonth(state.todayIso.take(7))
    val pendingCount = state.pendingCountToday()

    val filteredServices = remember(state.services, state.logs, state.todayIso, filter) {
        state.services
            .filter { svc ->
                val engine = runCatching { ServiceEngine.valueOf(svc.engine) }.getOrDefault(ServiceEngine.QUANTITY)
                val log = state.logFor(svc.id, state.todayIso)
                when (filter) {
                    TodayFilter.ALL -> true
                    TodayFilter.PENDING -> log == null && engine != ServiceEngine.ON_DEMAND
                    TodayFilter.QUANTITY -> engine == ServiceEngine.QUANTITY
                    TodayFilter.MONTHLY -> engine == ServiceEngine.MONTHLY
                }
            }
            .sortedWith(
                compareBy<ServiceEntity> { svc ->
                    val engine = runCatching { ServiceEngine.valueOf(svc.engine) }.getOrDefault(ServiceEngine.QUANTITY)
                    val log = state.logFor(svc.id, state.todayIso)
                    when {
                        log == null && engine != ServiceEngine.ON_DEMAND -> 0
                        log == null -> 1
                        else -> 2
                    }
                }.thenBy { it.sortOrder }.thenBy { it.createdAt }.thenBy { it.id }
            )
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(state.prefs.householdName, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = p.ink, letterSpacing = (-0.4).sp)
                    Text(dateLabel, fontSize = 12.sp, color = p.muted)
                }
                Row(
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (state.prefs.holidayMode) p.warnBg else p.card)
                        .border(1.dp, if (state.prefs.holidayMode) p.warn else p.border, RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleHoliday)
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.BeachAccess,
                        contentDescription = s.holiday,
                        tint = if (state.prefs.holidayMode) p.warn else p.muted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        s.holiday,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.prefs.holidayMode) p.warn else p.muted
                    )
                }
            }
        }

        item(key = "hero") {
            MatteCard(cornerRadius = 24.dp, containerColor = p.card) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.runningTotal.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = p.muted, letterSpacing = 0.8.sp)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "₹${BillingEngine.fmtNum(animatedTotal.toDouble())}",
                            fontSize = 31.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.ink,
                            letterSpacing = (-0.8).sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(
                                label = "$pendingCount ${s.pending}",
                                fg = if (pendingCount > 0) p.warn else p.ok,
                                bg = if (pendingCount > 0) p.warnBg else p.okBg,
                                icon = if (pendingCount > 0) Icons.Rounded.Schedule else Icons.Rounded.Check
                            )
                            if (monthSettled > 0) {
                                StatusPill(
                                    label = "Paid ₹${BillingEngine.fmtNum(monthSettled)}",
                                    fg = p.ok,
                                    bg = p.okBg
                                )
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BudgetArcGauge(progress = budgetRatio)
                        Text(
                            "of ₹${BillingEngine.fmtNum(state.prefs.monthlyBudget.toDouble())}",
                            fontSize = 10.sp,
                            color = p.muted
                        )
                    }
                }
                if (state.services.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Swipe → Done · Swipe ← Missed · Tap to edit",
                            fontSize = 10.sp,
                            color = p.soft,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.ink)
                                .clickable(onClick = onMarkAllDone)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = p.bg, modifier = Modifier.size(14.dp))
                            Text(s.allDone, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.bg)
                        }
                    }
                }
            }
        }

        if (state.services.isNotEmpty()) {
            item(key = "filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MatteChip(s.filterAll, filter == TodayFilter.ALL, { filter = TodayFilter.ALL })
                    MatteChip("${s.filterPending} ($pendingCount)", filter == TodayFilter.PENDING, { filter = TodayFilter.PENDING })
                    MatteChip(s.filterQty, filter == TodayFilter.QUANTITY, { filter = TodayFilter.QUANTITY })
                    MatteChip(s.filterMonthly, filter == TodayFilter.MONTHLY, { filter = TodayFilter.MONTHLY })
                }
            }
        }

        if (state.services.isEmpty()) {
            item(key = "emptyAll") {
                MatteCard {
                    Text("Your ledger is clean and ready at ₹0.", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.ink)
                    Spacer(Modifier.height(4.dp))
                    Text("Tap the orange + button below to add your first household service.", fontSize = 13.sp, color = p.muted)
                }
            }
        } else if (filteredServices.isEmpty()) {
            item(key = "emptyFilter") {
                MatteCard {
                    Text(
                        text = if (filter == TodayFilter.PENDING) "All scheduled services are marked for today." else "No services match this filter.",
                        fontSize = 13.sp,
                        color = p.muted
                    )
                }
            }
        } else {
            items(filteredServices, key = { it.id }) { svc ->
                val log = state.logFor(svc.id, state.todayIso)
                val calc = state.calcForService(svc)
                val rate = state.currentRateFor(svc)
                TodayServiceCard(
                    service = svc,
                    log = log,
                    allLogs = state.logs,
                    todayIso = state.todayIso,
                    rate = rate,
                    runningAmount = calc.totalDue,
                    doneLabel = s.done,
                    missedLabel = s.missed,
                    onMarkDone = { onQuickMark(svc, LogStatus.DELIVERED) },
                    onMarkMissed = { onQuickMark(svc, LogStatus.MISSED) },
                    onTapEdit = { onEditServiceLog(svc, log) }
                )
            }
        }

        item(key = "bottomSpacer") { AnimatedSheetSpacer(92.dp) }
    }
}

@Composable
private fun TodayServiceCard(
    service: ServiceEntity,
    log: DailyLogEntity?,
    allLogs: List<DailyLogEntity>,
    todayIso: String,
    rate: Double,
    runningAmount: Double,
    doneLabel: String,
    missedLabel: String,
    onMarkDone: () -> Unit,
    onMarkMissed: () -> Unit,
    onTapEdit: () -> Unit
) {
    val p = LocalMattePalette.current
    val locked = log?.settledCycleId != null
    var rawDragX by remember { mutableFloatStateOf(0f) }
    val offsetX by animateFloatAsState(targetValue = rawDragX, label = "swipeX")

    val statusPillData = when (log?.status) {
        LogStatus.DELIVERED.name -> {
            val label = if (service.engine == ServiceEngine.MONTHLY.name) doneLabel
            else "${BillingEngine.fmtQtyWithUnit(log.quantity, service.unitLabel)} · $doneLabel"
            Triple(label, p.ok, p.okBg)
        }
        LogStatus.MISSED.name -> Triple(missedLabel, p.err, p.errBg)
        LogStatus.HOLIDAY.name -> Triple("Holiday", p.warn, p.warnBg)
        LogStatus.SKIPPED.name -> Triple("Skipped", p.muted, p.elev)
        else -> null
    }

    val rateSummary = when {
        rate <= 0.0 -> "Tap to set price in More"
        service.engine == ServiceEngine.MONTHLY.name -> "₹${BillingEngine.fmtNum(rate)}/month"
        else -> "₹${BillingEngine.fmtNum(rate)}/${service.unitLabel} · Due ₹${BillingEngine.fmtNum(runningAmount)}"
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        if (offsetX > 16f || offsetX < -16f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (offsetX > 0) p.okBg else p.errBg)
                    .padding(horizontal = 20.dp),
                contentAlignment = if (offsetX > 0) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = if (offsetX > 0) Icons.Rounded.Check else Icons.Rounded.Close,
                    contentDescription = null,
                    tint = if (offsetX > 0) p.ok else p.err
                )
            }
        }

        MatteCard(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), 0) }
                .pointerInput(service.id, locked) {
                    if (locked) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (rawDragX > 140f) onMarkDone()
                            else if (rawDragX < -140f) onMarkMissed()
                            rawDragX = 0f
                        },
                        onDragCancel = { rawDragX = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            rawDragX = (rawDragX + dragAmount).coerceIn(-190f, 190f)
                        }
                    )
                },
            borderColor = when (log?.status) {
                LogStatus.DELIVERED.name -> p.ok.copy(alpha = 0.35f)
                LogStatus.MISSED.name -> p.err.copy(alpha = 0.35f)
                else -> p.border
            },
            onClick = onTapEdit
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ServiceGlyph(service.iconKey, size = 44.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(service.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (locked) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = p.ok, modifier = Modifier.size(13.dp))
                        }
                    }
                    Text(
                        text = rateSummary,
                        fontSize = 11.sp,
                        color = if (rate <= 0.0) p.warn else p.muted,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeekDotStrip(serviceId = service.id, todayIso = todayIso, logs = allLogs)
                        if (statusPillData != null) {
                            StatusPill(label = statusPillData.first, fg = statusPillData.second, bg = statusPillData.third)
                        } else if (rate <= 0.0) {
                            StatusPill(label = "Set rate", fg = p.warn, bg = p.warnBg)
                        }
                    }
                }
                if (!locked) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (log?.status == LogStatus.MISSED.name) p.err else p.errBg)
                                .clickable(onClick = onMarkMissed),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = missedLabel,
                                tint = if (log?.status == LogStatus.MISSED.name) Color.White else p.err,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (log?.status == LogStatus.DELIVERED.name) p.ok else p.okBg)
                                .clickable(onClick = onMarkDone),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = doneLabel,
                                tint = if (log?.status == LogStatus.DELIVERED.name) Color.White else p.ok,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickEditLogSheet(
    service: ServiceEntity,
    dateIso: String,
    existingLog: DailyLogEntity?,
    currentRate: Double,
    strings: com.gharkahisab.app.i18n.HisabStrings,
    onSave: (status: LogStatus, qty: Double, reasonTag: String, note: String, proofUri: Uri?) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalMattePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val engine = remember(service.engine) {
        runCatching { ServiceEngine.valueOf(service.engine) }.getOrDefault(ServiceEngine.QUANTITY)
    }
    val rule = remember(service.iconKey, engine) {
        ServiceUnitRules.forIconKey(service.iconKey, engine)
    }

    var status by remember(service.id, dateIso, existingLog?.id) {
        mutableStateOf(
            runCatching { LogStatus.valueOf(existingLog?.status ?: LogStatus.DELIVERED.name) }
                .getOrDefault(LogStatus.DELIVERED)
        )
    }
    var qty by remember(service.id, dateIso, existingLog?.id) {
        mutableDoubleStateOf(existingLog?.quantity?.takeIf { it > 0 } ?: service.defaultQty)
    }
    // For liquid services (Milk), user can switch smoothly between L and mL tap pills — ZERO keyboard!
    var displayUnit by remember(service.id, dateIso, existingLog?.id) {
        val initQty = existingLog?.quantity?.takeIf { it > 0 } ?: service.defaultQty
        mutableStateOf(if (rule.isLiquidLiterMl && initQty < 1.0) "mL" else service.unitLabel)
    }
    var reasonTag by remember(service.id, dateIso, existingLog?.id) { mutableStateOf(existingLog?.reasonTag.orEmpty()) }
    var note by remember(service.id, dateIso, existingLog?.id) { mutableStateOf(existingLog?.note.orEmpty()) }
    var proofUri by remember(service.id, dateIso) { mutableStateOf<Uri?>(null) }
    val locked = existingLog?.settledCycleId != null

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) proofUri = uri
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.card,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ServiceGlyph(service.iconKey, size = 44.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(service.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.ink)
                    val rateTxt = if (currentRate > 0.0) "₹${BillingEngine.fmtNum(currentRate)}/${service.unitLabel}" else "Rate not set yet"
                    Text("$dateIso · $rateTxt", fontSize = 12.sp, color = p.muted)
                }
                if (locked) {
                    StatusPill("LOCKED", p.ok, p.okBg, Icons.Rounded.Lock)
                }
            }

            if (locked) {
                MatteCard(containerColor = p.okBg, borderColor = p.ok.copy(alpha = 0.4f)) {
                    Text("This entry is locked inside a settled receipt. To edit it, reopen that last cycle from the Hisab tab.", fontSize = 12.sp, color = p.ink)
                }
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) {
                    Text(strings.close)
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        LogStatus.DELIVERED to (if (engine == ServiceEngine.MONTHLY) "Present" else strings.done),
                        LogStatus.MISSED to (if (engine == ServiceEngine.MONTHLY) "Leave" else strings.missed),
                        LogStatus.HOLIDAY to strings.holiday
                    ).forEach { (st, lbl) ->
                        MatteChip(lbl, status == st, { status = st }, modifier = Modifier.weight(1f), accentSelected = true)
                    }
                }

                // Smart per-service quantity picker — ZERO calculator/keyboard!
                if (status == LogStatus.DELIVERED && rule.showQuantity) {
                    if (rule.isLiquidLiterMl) {
                        // Milk ONLY has two clean unit pills: L and mL
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Unit:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.muted)
                            listOf("mL", "L").forEach { u ->
                                MatteChip(u, displayUnit == u, {
                                    displayUnit = u
                                    if (u == "mL" && qty >= 1.5) qty = 0.5
                                    else if (u == "L" && qty < 0.5) qty = 0.5
                                }, modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    val activeUnit = if (rule.isLiquidLiterMl) displayUnit else service.unitLabel
                    val presets = ServiceUnitRules.presetsForUnit(rule, activeUnit)
                    val step = ServiceUnitRules.stepForUnit(rule, activeUnit)
                    val minVal = ServiceUnitRules.minForUnit(rule, activeUnit)

                    Text("Quantity", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.muted)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.forEach { preset ->
                            val lbl = if (rule.isLiquidLiterMl && activeUnit == "mL") "${(preset * 1000).roundToInt()} mL"
                            else if (rule.isLiquidLiterMl) "${BillingEngine.fmtQty(preset)} L"
                            else "${BillingEngine.fmtQty(preset)}"
                            MatteChip(
                                label = lbl,
                                selected = abs(qty - preset) < 0.01,
                                onClick = { qty = preset },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(p.elev)
                                .border(1.dp, p.border, CircleShape)
                                .clickable { qty = (qty - step).coerceAtLeast(minVal) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = p.ink)
                        }
                        val qtyText = if (rule.isLiquidLiterMl && activeUnit == "mL") {
                            "${(qty * 1000).roundToInt()} mL (${BillingEngine.fmtQty(qty)} L)"
                        } else {
                            BillingEngine.fmtQtyWithUnit(qty, service.unitLabel)
                        }
                        val amountPreview = if (currentRate > 0.0) " = ₹${BillingEngine.fmtNum(qty * currentRate)}" else ""
                        Text(
                            text = "$qtyText$amountPreview",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.ink
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(p.elev)
                                .border(1.dp, p.border, CircleShape)
                                .clickable { qty = (qty + step).coerceAtMost(50.0) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = p.ink)
                        }
                    }
                    if (currentRate <= 0.0) {
                        StatusPill("Tip: Set price in More tab to calculate bill automatically", p.warn, p.warnBg)
                    }
                }

                // Reason tags
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Extra", "Guest", "Travel", "Quality", "Closed").forEach { tag ->
                        MatteChip(tag, reasonTag == tag, { reasonTag = if (reasonTag == tag) "" else tag })
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = p.brand,
                        unfocusedBorderColor = p.border
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = { photoPicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = p.ink, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            proofUri != null -> "Proof photo selected ✓"
                            !existingLog?.proofPhotoPath.isNullOrBlank() -> "Proof attached (tap to replace)"
                            else -> strings.attachProof
                        },
                        color = p.ink,
                        fontSize = 13.sp
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (existingLog != null) {
                        OutlinedButton(
                            onClick = { onClear(); onDismiss() },
                            modifier = Modifier.height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, p.err.copy(alpha = 0.5f))
                        ) {
                            Text("Clear", color = p.err, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Button(
                        onClick = {
                            onSave(status, qty, reasonTag, note, proofUri)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.brand, contentColor = Color.White)
                    ) {
                        Text(strings.saveEntry, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActionSheet(
    strings: com.gharkahisab.app.i18n.HisabStrings,
    onAddOnDemand: () -> Unit,
    onRecordSettlement: () -> Unit,
    onNewService: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalMattePalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = p.card,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(strings.quickAction, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.ink)
            listOf(
                Triple(strings.addOnDemand, "Log laundry, ironing, or extra quantity", onAddOnDemand),
                Triple(strings.recordSettlement, "Close a billing cycle and save payment proof offline", onRecordSettlement),
                Triple(strings.newService, "Add Milk, Maid, Newspaper, Tiffin or custom service", onNewService)
            ).forEach { (title, sub, act) ->
                MatteCard(
                    containerColor = p.elev,
                    onClick = { onDismiss(); act() }
                ) {
                    Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.ink)
                    Spacer(Modifier.height(2.dp))
                    Text(sub, fontSize = 12.sp, color = p.muted)
                }
            }
        }
    }
}
