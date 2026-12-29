package com.gharkahisab.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gharkahisab.app.HisabUiState
import com.gharkahisab.app.data.db.DailyLogEntity
import com.gharkahisab.app.data.db.ServiceEntity
import com.gharkahisab.app.domain.calc.BillingEngine
import com.gharkahisab.app.domain.model.LogStatus
import com.gharkahisab.app.ui.components.AnimatedSheetSpacer
import com.gharkahisab.app.ui.components.MatteCard
import com.gharkahisab.app.ui.components.MatteChip
import com.gharkahisab.app.ui.components.ServiceGlyph
import com.gharkahisab.app.ui.components.StatusPill
import com.gharkahisab.app.ui.theme.LocalMattePalette
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun CalendarScreen(
    state: HisabUiState,
    onEditDayService: (ServiceEntity, String, DailyLogEntity?) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalMattePalette.current
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedServiceId by remember { mutableStateOf<String?>(null) } // null = All
    var selectedDate by remember { mutableStateOf(LocalDate.parse(state.todayIso)) }

    val monthLabel = remember(currentMonth) { currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")) }
    val firstOfMonth = currentMonth.atDay(1)
    val startOffset = firstOfMonth.dayOfWeek.value - 1 // Mon=0..Sun=6
    val daysInMonth = currentMonth.lengthOfMonth()

    val relevantCycles = remember(state.settledCycles, selectedServiceId) {
        if (selectedServiceId == null) state.settledCycles else state.settledCycles.filter { it.serviceId == selectedServiceId }
    }
    val selectedDayIso = selectedDate.toString()
    val servicesToShow = remember(state.services, selectedServiceId) {
        if (selectedServiceId == null) state.services else state.services.filter { it.id == selectedServiceId }
    }

    LazyColumn(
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
                Text(state.strings.tabDates, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = p.ink)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(p.card)
                            .border(1.dp, p.border, CircleShape)
                            .clickable { currentMonth = currentMonth.minusMonths(1) },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.ChevronLeft, contentDescription = "Prev", tint = p.ink) }
                    Text(monthLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.ink, modifier = Modifier.padding(horizontal = 4.dp))
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(p.card)
                            .border(1.dp, p.border, CircleShape)
                            .clickable { currentMonth = currentMonth.plusMonths(1) },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", tint = p.ink) }
                }
            }
        }

        // Service Filter Chips
        item(key = "svcFilter") {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MatteChip("All Services", selectedServiceId == null, { selectedServiceId = null })
                state.services.forEach { svc ->
                    MatteChip(svc.name, selectedServiceId == svc.id, { selectedServiceId = svc.id })
                }
            }
        }

        // Calendar Grid Card with Continuous Settled Highlight Ribbon
        item(key = "grid") {
            MatteCard(cornerRadius = 24.dp) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                        Text(
                            d,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.muted
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))

                val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (row in 0 until totalCells / 7) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (col in 0 until 7) {
                                val cellIndex = row * 7 + col
                                val dayNum = cellIndex - startOffset + 1
                                if (dayNum < 1 || dayNum > daysInMonth) {
                                    Spacer(Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val date = currentMonth.atDay(dayNum)
                                    val iso = date.toString()
                                    val isToday = iso == state.todayIso
                                    val isSelected = date == selectedDate
                                    val inSettled = relevantCycles.any { iso >= it.startDate && iso <= it.endDate }
                                    val isSettledStart = relevantCycles.any { iso == it.startDate }
                                    val isSettledEnd = relevantCycles.any { iso == it.endDate }

                                    val dayLogs = if (selectedServiceId == null) {
                                        state.logs.filter { it.logDate == iso }
                                    } else {
                                        state.logs.filter { it.serviceId == selectedServiceId && it.logDate == iso }
                                    }
                                    val hasDelivered = dayLogs.any { it.status == LogStatus.DELIVERED.name }
                                    val hasMissed = dayLogs.any { it.status == LogStatus.MISSED.name }
                                    val hasHoliday = dayLogs.any { it.status == LogStatus.HOLIDAY.name }

                                    val ribbonShape = RoundedCornerShape(
                                        topStart = if (isSettledStart || col == 0) 10.dp else 0.dp,
                                        bottomStart = if (isSettledStart || col == 0) 10.dp else 0.dp,
                                        topEnd = if (isSettledEnd || col == 6) 10.dp else 0.dp,
                                        bottomEnd = if (isSettledEnd || col == 6) 10.dp else 0.dp
                                    )

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .background(if (inSettled) p.okBg else Color.Transparent, ribbonShape)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) p.ink else Color.Transparent)
                                            .border(
                                                width = if (isToday && !isSelected) 1.5.dp else 0.dp,
                                                color = if (isToday && !isSelected) p.brand else Color.Transparent,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { selectedDate = date },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                            Text(
                                                text = "$dayNum",
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                color = when {
                                                    isSelected -> p.bg
                                                    inSettled -> p.ok
                                                    else -> p.ink
                                                }
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                if (hasDelivered) Box(Modifier.size(4.5.dp).clip(CircleShape).background(if (isSelected) p.bg else p.ok))
                                                if (hasMissed) Box(Modifier.size(4.5.dp).clip(CircleShape).background(p.err))
                                                if (hasHoliday) Box(Modifier.size(4.5.dp).clip(CircleShape).background(p.warn))
                                                if (isSettledEnd) Box(Modifier.size(4.5.dp).clip(CircleShape).background(p.info))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot("Delivered", p.ok)
                    LegendDot("Missed", p.err)
                    LegendDot("Holiday", p.warn)
                    LegendDot("Locked Settled", p.info)
                }
            }
        }

        // Day Summary Header
        item(key = "daySummaryTitle") {
            val isFuture = selectedDate.isAfter(LocalDate.parse(state.todayIso))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedDate.format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy")),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.ink
                )
                if (isFuture) {
                    StatusPill("Pre-Mark Future Day", p.info, p.infoBg)
                }
            }
        }

        items(servicesToShow, key = { "${selectedDayIso}_${it.id}" }) { svc ->
            val log = state.logFor(svc.id, selectedDayIso)
            val locked = log?.settledCycleId != null
            MatteCard(onClick = { onEditDayService(svc, selectedDayIso, log) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ServiceGlyph(svc.iconKey, size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(svc.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.ink)
                        val desc = when (log?.status) {
                            LogStatus.DELIVERED.name -> "${BillingEngine.fmtQtyWithUnit(log.quantity, svc.unitLabel)} · Delivered${if (log.reasonTag.isNotBlank()) " · ${log.reasonTag}" else ""}"
                            LogStatus.MISSED.name -> "Missed${if (log.reasonTag.isNotBlank()) " · ${log.reasonTag}" else ""}"
                            LogStatus.HOLIDAY.name -> "Holiday / Paused"
                            else -> "Not logged yet — tap to mark"
                        }
                        Text(desc, fontSize = 12.sp, color = p.muted)
                    }
                    if (locked) {
                        StatusPill("LOCKED", p.ok, p.okBg, Icons.Rounded.Lock)
                    } else {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Day", tint = p.brand, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        item(key = "spacer") { AnimatedSheetSpacer(92.dp) }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    val p = LocalMattePalette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 10.sp, color = p.muted)
    }
}
