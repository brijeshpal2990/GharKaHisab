package com.gharkahisab.app.ui.reports

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.gharkahisab.app.HisabUiState
import com.gharkahisab.app.data.db.ServiceEntity
import com.gharkahisab.app.data.db.SettledCycleEntity
import com.gharkahisab.app.domain.calc.BillingEngine
import com.gharkahisab.app.domain.model.PaymentMode
import com.gharkahisab.app.export.TicketReceiptExporter
import com.gharkahisab.app.i18n.HisabStrings
import com.gharkahisab.app.ui.components.AnimatedSheetSpacer
import com.gharkahisab.app.ui.components.MatteCard
import com.gharkahisab.app.ui.components.MatteChip
import com.gharkahisab.app.ui.components.ProofPhotoViewerDialog
import com.gharkahisab.app.ui.components.ServiceGlyph
import com.gharkahisab.app.ui.components.StatusPill
import com.gharkahisab.app.ui.theme.LocalMattePalette
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun ReportsScreen(
    state: HisabUiState,
    openSettleServiceId: String?,
    onClearOpenSettle: () -> Unit,
    onSettle: (serviceId: String, settlementDay: LocalDate, includeToday: Boolean, amountPaid: Double, mode: PaymentMode, customMode: String, note: String, proofUri: Uri?) -> Unit,
    onReopenLast: (String) -> Unit,
    onSharePdf: (ServiceEntity) -> Unit,
    onSavePng: (ServiceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalMattePalette.current
    val s = state.strings
    var tab by remember { mutableIntStateOf(0) } // 0 = Running, 1 = Locked Archive
    var settleTarget by remember(openSettleServiceId, state.services) {
        mutableStateOf(openSettleServiceId?.let { id -> state.services.firstOrNull { it.id == id } })
    }
    var ticketPreviewSvc by remember { mutableStateOf<ServiceEntity?>(null) }
    var viewProof by remember { mutableStateOf<Pair<String, String>?>(null) }
    var reopenConfirmSvcId by remember { mutableStateOf<String?>(null) }

    // 3-month spend bars (current + previous 2 months)
    val spendBars = remember(state.settledCycles, state.services, state.logs, state.rates, state.todayIso) {
        val nowYm = YearMonth.now()
        (2 downTo 0).map { offset ->
            val ym = nowYm.minusMonths(offset.toLong())
            val key = ym.toString()
            val label = ym.format(DateTimeFormatter.ofPattern("MMM"))
            val settled = state.settledCycles.filter { it.endDate.startsWith(key) }.sumOf { it.amountPaid }
            val value = if (offset == 0) settled + state.runningTotal() else settled
            label to value
        }
    }
    val maxBar = (spendBars.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(100.0)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Text(s.tabHisab, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = p.ink)
        }

        // 3-Month Spend Comparison Card
        item(key = "bars") {
            MatteCard(cornerRadius = 22.dp) {
                Text("3-MONTH SPEND SNAPSHOT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = p.muted, letterSpacing = 0.8.sp)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(92.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    spendBars.forEachIndexed { idx, (label, amount) ->
                        val ratio = (amount / maxBar).toFloat().coerceIn(0.08f, 1f)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("₹${BillingEngine.fmtNum(amount)}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = p.ink)
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height((56 * ratio).dp)
                                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                    .background(if (idx == 2) p.brand else p.border)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(label, fontSize = 11.sp, color = p.muted, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Segmented toggle: Running | Locked Archive
        item(key = "tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(p.elev)
                    .border(1.dp, p.border, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(0 to "${s.runningTab} (${state.services.size})", 1 to "${s.archiveTab} (${state.settledCycles.size})").forEach { (idx, label) ->
                    val active = tab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) p.card else Color.Transparent)
                            .border(if (active) 1.dp else 0.dp, if (active) p.border else Color.Transparent, RoundedCornerShape(12.dp))
                            .clickable { tab = idx },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) p.ink else p.muted)
                    }
                }
            }
        }

        if (tab == 0) {
            items(state.services, key = { "run_${it.id}" }) { svc ->
                val calc = state.calcForService(svc)
                val splitText = BillingEngine.formatSplitSummary(calc, svc.unitLabel)
                MatteCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ServiceGlyph(svc.iconKey, size = 42.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(svc.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.ink)
                            Text("${calc.startDate} → ${calc.endDate}", fontSize = 11.sp, color = p.muted)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("₹${BillingEngine.fmtNum(calc.totalDue)}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = p.ink)
                            StatusPill(s.inProgressBadge, p.warn, p.warnBg, Icons.Rounded.Schedule)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(splitText, fontSize = 11.sp, color = p.muted, lineHeight = 16.sp)
                    if (calc.carryForwardIn != 0.0) {
                        Spacer(Modifier.height(4.dp))
                        val label = if (calc.carryForwardIn > 0) "Carry-forward due: +₹${BillingEngine.fmtNum(calc.carryForwardIn)}"
                        else "Advance credit: -₹${BillingEngine.fmtNum(-calc.carryForwardIn)}"
                        StatusPill(label, p.info, p.infoBg)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { ticketPreviewSvc = svc },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, p.border)
                        ) {
                            Icon(Icons.Rounded.Receipt, contentDescription = null, tint = p.ink, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ticket PDF", color = p.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { settleTarget = svc },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.brand, contentColor = Color.White)
                        ) {
                            Text(s.settleNow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            if (state.settledCycles.isEmpty()) {
                item(key = "emptyArchive") {
                    MatteCard {
                        Text("No settled receipts yet. Tap \"Settle Now\" on any running service to lock a cycle.", fontSize = 13.sp, color = p.muted)
                    }
                }
            } else {
                val latestByService = state.settledCycles.groupBy { it.serviceId }.mapValues { (_, list) -> list.maxByOrNull { it.settledAt }?.id }
                items(state.settledCycles, key = { it.id }) { cyc ->
                    val svc = state.services.firstOrNull { it.id == cyc.serviceId }
                    val isLatest = latestByService[cyc.serviceId] == cyc.id
                    val modeLabel = if (cyc.paymentMode == PaymentMode.OTHERS.name && cyc.customPaymentMode.isNotBlank()) cyc.customPaymentMode else cyc.paymentMode
                    MatteCard(borderColor = p.ok.copy(alpha = 0.35f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(svc?.name ?: "Service", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.ink)
                                Text("${cyc.startDate} → ${cyc.endDate}", fontSize = 11.sp, color = p.muted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("₹${BillingEngine.fmtNum(cyc.amountPaid)}", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = p.ok)
                                StatusPill(s.settledBadge, p.ok, p.okBg, Icons.Rounded.Lock)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Paid via $modeLabel · Delivered: ${cyc.dayCountDelivered} · Missed: ${cyc.dayCountMissed}", fontSize = 11.sp, color = p.muted)
                        if (cyc.rateSplitSummary.isNotBlank()) {
                            Text(cyc.rateSplitSummary, fontSize = 11.sp, color = p.soft, lineHeight = 15.sp)
                        }
                        if (cyc.carryForwardOut != 0.0) {
                            Spacer(Modifier.height(4.dp))
                            val txt = if (cyc.carryForwardOut > 0) "Balance carried out: ₹${BillingEngine.fmtNum(cyc.carryForwardOut)}"
                            else "Advance carried out: ₹${BillingEngine.fmtNum(-cyc.carryForwardOut)}"
                            StatusPill(txt, p.info, p.infoBg)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (!cyc.proofPhotoPath.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = { viewProof = cyc.proofPhotoPath to "${svc?.name ?: "Receipt"} Proof" },
                                    modifier = Modifier.height(42.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, p.border)
                                ) {
                                    Icon(Icons.Rounded.Visibility, contentDescription = null, tint = p.ink, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Proof", color = p.ink, fontSize = 12.sp)
                                }
                            }
                            if (svc != null) {
                                OutlinedButton(
                                    onClick = { ticketPreviewSvc = svc },
                                    modifier = Modifier.height(42.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, p.border)
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = p.ink, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Statement", color = p.ink, fontSize = 12.sp)
                                }
                            }
                            if (isLatest) {
                                TextButton(onClick = { reopenConfirmSvcId = cyc.serviceId }) {
                                    Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = p.warn, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.reopen, color = p.warn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "spacer") { AnimatedSheetSpacer(92.dp) }
    }

    settleTarget?.let { svc ->
        SettlementSheet(
            service = svc,
            state = state,
            strings = s,
            onConfirm = { day, includeToday, paid, mode, custom, note, uri ->
                onSettle(svc.id, day, includeToday, paid, mode, custom, note, uri)
                settleTarget = null
                onClearOpenSettle()
            },
            onDismiss = {
                settleTarget = null
                onClearOpenSettle()
            }
        )
    }

    ticketPreviewSvc?.let { svc ->
        TicketPreviewDialog(
            service = svc,
            state = state,
            strings = s,
            onSharePdf = { onSharePdf(svc) },
            onSavePng = { onSavePng(svc) },
            onDismiss = { ticketPreviewSvc = null }
        )
    }

    viewProof?.let { (path, title) ->
        ProofPhotoViewerDialog(photoPath = path, title = title, onDismiss = { viewProof = null })
    }

    reopenConfirmSvcId?.let { svcId ->
        AlertDialog(
            onDismissRequest = { reopenConfirmSvcId = null },
            containerColor = p.card,
            title = { Text("Reopen last settled cycle?", fontWeight = FontWeight.Bold, color = p.ink) },
            text = { Text("Its locked entries will become editable again and the active cycle start date will move back.", color = p.muted, fontSize = 13.sp) },
            confirmButton = {
                Button(
                    onClick = { onReopenLast(svcId); reopenConfirmSvcId = null },
                    colors = ButtonDefaults.buttonColors(containerColor = p.warn, contentColor = Color.White)
                ) { Text("Reopen") }
            },
            dismissButton = {
                TextButton(onClick = { reopenConfirmSvcId = null }) { Text(s.cancel, color = p.muted) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettlementSheet(
    service: ServiceEntity,
    state: HisabUiState,
    strings: HisabStrings,
    onConfirm: (day: LocalDate, includeToday: Boolean, amountPaid: Double, mode: PaymentMode, customMode: String, note: String, proofUri: Uri?) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalMattePalette.current
    val today = remember(state.todayIso) { LocalDate.parse(state.todayIso) }
    var includeToday by remember { mutableStateOf(true) }
    val (endIso, nextStartIso) = remember(today, includeToday) { BillingEngine.settlementDates(today, includeToday) }
    val calc = remember(service, endIso, state.logs, state.rates) {
        val safeEnd = if (endIso < service.activeCycleStartDate) service.activeCycleStartDate else endIso
        BillingEngine.calculateCycle(service, service.activeCycleStartDate, safeEnd, state.logs, state.rates, service.carryForwardAmount)
    }

    var amountText by remember(service.id, calc.totalDue) { mutableStateOf(BillingEngine.fmtNum(calc.totalDue.coerceAtLeast(0.0))) }
    var mode by remember(service.id) { mutableStateOf(PaymentMode.CASH) }
    var customMode by remember(service.id) { mutableStateOf("") }
    var note by remember(service.id) { mutableStateOf("") }
    var proofUri by remember(service.id) { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) proofUri = uri
    }

    val enteredPaid = amountText.toDoubleOrNull() ?: 0.0
    val carryOut = BillingEngine.round2(calc.totalDue - enteredPaid)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = p.card,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ServiceGlyph(service.iconKey, size = 42.dp)
                Column {
                    Text("Settle ${service.name}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.ink)
                    Text("${calc.startDate} → $endIso  (Next starts $nextStartIso)", fontSize = 11.sp, color = p.muted)
                }
            }

            // Cutoff choice
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MatteChip(strings.includeToday, includeToday, { includeToday = true }, modifier = Modifier.weight(1f), accentSelected = true)
                MatteChip(strings.excludeToday, !includeToday, { includeToday = false }, modifier = Modifier.weight(1f), accentSelected = true)
            }

            MatteCard(containerColor = p.elev) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Due", fontSize = 13.sp, color = p.muted)
                    Text("₹${BillingEngine.fmtNum(calc.totalDue)}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = p.ink)
                }
                Spacer(Modifier.height(4.dp))
                Text(BillingEngine.formatSplitSummary(calc, service.unitLabel), fontSize = 11.sp, color = p.muted)
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount Paid (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = p.brand, unfocusedBorderColor = p.border),
                modifier = Modifier.fillMaxWidth()
            )
            if (carryOut != 0.0) {
                StatusPill(
                    label = if (carryOut > 0) "Remaining ₹${BillingEngine.fmtNum(carryOut)} carries forward as due"
                    else "Extra ₹${BillingEngine.fmtNum(-carryOut)} saved as advance credit",
                    fg = p.info,
                    bg = p.infoBg
                )
            }

            Text(strings.paymentMode, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.muted)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PaymentMode.entries.forEach { m ->
                    MatteChip(m.label, mode == m, { mode = m }, modifier = Modifier.weight(1f), accentSelected = true)
                }
            }
            if (mode == PaymentMode.OTHERS) {
                OutlinedTextField(
                    value = customMode,
                    onValueChange = { customMode = it },
                    label = { Text("Enter payment method name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = { picker.launch("image/*") },
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, p.border)
            ) {
                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = p.ink, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (proofUri != null) "Proof photo attached ✓" else strings.attachProof, color = p.ink, fontSize = 12.sp)
            }

            Button(
                onClick = { onConfirm(today, includeToday, enteredPaid, mode, customMode, note, proofUri) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.brand, contentColor = Color.White)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.confirmSettle, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TicketPreviewDialog(
    service: ServiceEntity,
    state: HisabUiState,
    strings: HisabStrings,
    onSharePdf: () -> Unit,
    onSavePng: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalMattePalette.current
    val settled = remember(state.settledCycles, service.id) { state.settledCycles.filter { it.serviceId == service.id }.take(2) }
    val running = remember(state, service.id) { state.calcForService(service) }
    val qrSummary = remember(service, settled, running) {
        "GharKaHisab|${state.prefs.householdName}|${service.name}|Due:${BillingEngine.fmtNum(running.totalDue)}|From:${running.startDate}|To:${running.endDate}"
    }
    val qrBitmap = remember(qrSummary) { TicketReceiptExporter.generateQr(qrSummary, 220) }

    Dialog(onDismissRequest = onDismiss) {
        Box(modifier = Modifier.fillMaxWidth()) {
            MatteCard(cornerRadius = 24.dp, containerColor = p.card) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(service.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.ink)
                        Text("${state.prefs.householdName} · Offline Statement", fontSize = 11.sp, color = p.muted)
                    }
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = p.muted) }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = p.border)
                Spacer(Modifier.height(10.dp))

                // Settled locked section
                settled.forEach { c ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.okBg)
                            .border(1.dp, p.ok.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(10.dp)
                    ) {
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${c.startDate} → ${c.endDate}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.ok)
                                Text("₹${BillingEngine.fmtNum(c.amountPaid)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.ok)
                            }
                            Text("${strings.settledBadge} · ${c.paymentMode}", fontSize = 10.sp, color = p.ok)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // Running in-progress section
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.warnBg)
                        .border(1.dp, p.warn.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(10.dp)
                ) {
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${running.startDate} → ${running.endDate}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.warn)
                            Text("₹${BillingEngine.fmtNum(running.totalDue)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.warn)
                        }
                        Text("${strings.inProgressBadge} · ${BillingEngine.formatSplitSummary(running, service.unitLabel)}", fontSize = 10.sp, color = p.warn)
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("CURRENT BALANCE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = p.muted)
                        Text("₹${BillingEngine.fmtNum(running.totalDue)}", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = p.ink)
                        Text("Scan QR for offline summary", fontSize = 10.sp, color = p.soft)
                    }
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "QR Summary",
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, p.border, RoundedCornerShape(10.dp))
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onSavePng,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, p.border)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = p.ink, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(strings.savePng, color = p.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onSharePdf,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.brand, contentColor = Color.White)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(strings.savePdf, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Perforated side cutouts giving crisp matte ticket aesthetic
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (-10).dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0x88000000))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 10.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0x88000000))
            )
        }
    }
}
