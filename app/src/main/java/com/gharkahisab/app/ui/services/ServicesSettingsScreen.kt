package com.gharkahisab.app.ui.services

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gharkahisab.app.HisabUiState
import com.gharkahisab.app.data.db.RateHistoryEntity
import com.gharkahisab.app.data.db.ServiceEntity
import com.gharkahisab.app.data.db.ServicePauseEntity
import com.gharkahisab.app.domain.calc.BillingEngine
import com.gharkahisab.app.domain.model.BillingCycleType
import com.gharkahisab.app.domain.model.DeductionBasis
import com.gharkahisab.app.domain.model.DeviceTier
import com.gharkahisab.app.domain.model.HouseholdTemplates
import com.gharkahisab.app.domain.model.ServiceEngine
import com.gharkahisab.app.domain.model.ServiceUnitRules
import com.gharkahisab.app.domain.model.ThemeMode
import com.gharkahisab.app.i18n.Strings
import com.gharkahisab.app.ui.components.AnimatedSheetSpacer
import com.gharkahisab.app.ui.components.MatteCard
import com.gharkahisab.app.ui.components.MatteChip
import com.gharkahisab.app.ui.components.MoreLanguagesDialog
import com.gharkahisab.app.ui.components.ServiceGlyph
import com.gharkahisab.app.ui.components.StatusPill
import com.gharkahisab.app.ui.theme.LocalMattePalette
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ServicesSettingsScreen(
    state: HisabUiState,
    openNewService: Boolean,
    onClearOpenNewService: () -> Unit,
    onSaveService: (
        existingId: String?, name: String, subtitle: String, iconKey: String,
        engine: ServiceEngine, billingCycleType: BillingCycleType, customCycleDay: Int,
        defaultQty: Double, unitLabel: String, rate: Double, rateEffectiveFrom: String,
        scheduleMask: Int, alternateDays: Boolean, freeLeavesPerMonth: Int,
        deductionBasis: DeductionBasis, weekendRateOverride: Double?,
        vendorName: String, vendorPhone: String, pinnedToWidget: Boolean
    ) -> Unit,
    onAddRateHistory: (String, String, Double) -> Unit,
    onDeleteRateHistory: (Long) -> Unit,
    onAddPause: (String, String, String, String) -> Unit,
    onDeletePause: (Long) -> Unit,
    onArchiveService: (String) -> Unit,
    onPinWidget: (String, Boolean) -> Unit,
    onLanguageChange: (String) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onBudgetChange: (Float) -> Unit,
    onReminderChange: (Boolean, Int, Int) -> Unit,
    onAppLockChange: (Boolean) -> Unit,
    onRequestBlurToggle: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onSoundsChange: (Boolean) -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: (Uri) -> Unit,
    onResetAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val p = LocalMattePalette.current
    val s = state.strings
    var editingService by remember { mutableStateOf<ServiceEntity?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showLangDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(openNewService) {
        if (openNewService) {
            editingService = null
            showAddSheet = true
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onRestoreBackup(uri)
    }

    val langDisplay = remember(state.prefs.languageCode) {
        Strings.supportedLanguages.firstOrNull { it.code == state.prefs.languageCode }?.nativeName ?: "English"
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
                Text(s.settings, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = p.ink)
                Button(
                    onClick = { editingService = null; showAddSheet = true },
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.brand, contentColor = Color.White)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (state.services.isEmpty()) {
            item(key = "noSvc") {
                MatteCard(onClick = { editingService = null; showAddSheet = true }) {
                    Text("No services added yet", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.ink)
                    Text("Tap Add above to create your first household service.", fontSize = 12.sp, color = p.muted)
                }
            }
        } else {
            items(state.services, key = { "svc_${it.id}" }) { svc ->
                val rate = state.currentRateFor(svc)
                val metaText = if (rate > 0.0) {
                    "${svc.engine} · ₹${BillingEngine.fmtNum(rate)}/${svc.unitLabel}" +
                        if (svc.vendorName.isNotBlank()) " · ${svc.vendorName}" else ""
                } else {
                    "${svc.engine} · Price not set yet"
                }
                MatteCard(onClick = { editingService = svc; showAddSheet = true }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ServiceGlyph(svc.iconKey, size = 42.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(svc.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.ink)
                                if (svc.pinnedToWidget) {
                                    Icon(Icons.Rounded.PushPin, contentDescription = "Widget", tint = p.brand, modifier = Modifier.size(13.dp))
                                }
                            }
                            Text(metaText, fontSize = 11.sp, color = if (rate <= 0.0) p.warn else p.muted)
                        }
                        if (svc.vendorPhone.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(p.okBg)
                                    .clickable {
                                        runCatching {
                                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${svc.vendorPhone}"))
                                            context.startActivity(intent)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = s.call, tint = p.ok, modifier = Modifier.size(19.dp))
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(p.elev)
                                .clickable { editingService = svc; showAddSheet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = p.muted, modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }

        item(key = "prefsTitle") {
            Spacer(Modifier.height(4.dp))
            Text("PREFERENCES", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = p.muted, letterSpacing = 0.8.sp)
        }

        item(key = "prefsCard") {
            MatteCard {
                SettingRow(
                    icon = Icons.Rounded.Language,
                    title = s.language,
                    subtitle = langDisplay,
                    onClick = { showLangDialog = true }
                )
                HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = p.muted, modifier = Modifier.size(19.dp))
                    Text(s.theme, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.ink, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        MatteChip(
                            label = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                            selected = state.prefs.themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(s.budgetLabel, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.ink)
                    Text("₹${BillingEngine.fmtNum(state.prefs.monthlyBudget.toDouble())}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.brand)
                }
                Slider(
                    value = state.prefs.monthlyBudget.coerceIn(1000f, 30000f),
                    onValueChange = { onBudgetChange((it / 500f).toInt() * 500f) },
                    valueRange = 1000f..30000f,
                    colors = SliderDefaults.colors(thumbColor = p.brand, activeTrackColor = p.brand)
                )
                HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 6.dp))

                SettingSwitchRow(
                    icon = Icons.Rounded.Notifications,
                    title = s.reminderLabel,
                    subtitle = String.format(java.util.Locale.US, "%02d:%02d daily local notification", state.prefs.reminderHour, state.prefs.reminderMinute),
                    checked = state.prefs.reminderEnabled,
                    onCheckedChange = { onReminderChange(it, state.prefs.reminderHour, state.prefs.reminderMinute) }
                )
                if (state.prefs.reminderEnabled) {
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(7, 8, 9, 20).forEach { hr ->
                            MatteChip(
                                label = "${hr}:00",
                                selected = state.prefs.reminderHour == hr,
                                onClick = { onReminderChange(true, hr, 0) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))

                SettingSwitchRow(
                    icon = Icons.Rounded.Lock,
                    title = s.appLock,
                    subtitle = "Require fingerprint / screen lock to open",
                    checked = state.prefs.appLockEnabled,
                    onCheckedChange = onAppLockChange
                )
            }
        }

        item(key = "motionTitle") {
            Spacer(Modifier.height(4.dp))
            Text("MOTION & FEEDBACK", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = p.muted, letterSpacing = 0.8.sp)
        }

        item(key = "motionCard") {
            MatteCard {
                val tierLabel = if (state.deviceCaps.tier == DeviceTier.FLAGSHIP) "Flagship / High-End" else "Standard / Budget"
                val capDetail = "${"%.1f".format(state.deviceCaps.totalRamGb)}GB RAM · ${state.deviceCaps.cpuCores} cores · ${state.deviceCaps.refreshRateHz.toInt()}Hz"
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Device Tier", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.ink)
                        Text(capDetail, fontSize = 10.sp, color = p.muted)
                    }
                    StatusPill(
                        label = tierLabel,
                        fg = if (state.deviceCaps.tier == DeviceTier.FLAGSHIP) p.ok else p.info,
                        bg = if (state.deviceCaps.tier == DeviceTier.FLAGSHIP) p.okBg else p.infoBg
                    )
                }

                SettingSwitchRow(
                    icon = Icons.Rounded.BlurOn,
                    title = s.blurTransitions,
                    subtitle = if (state.motionSettings.blurEnabled) "Active across sheets & modals" else "OFF for smooth 60fps performance",
                    checked = state.motionSettings.blurEnabled,
                    onCheckedChange = onRequestBlurToggle
                )
                HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))

                SettingSwitchRow(
                    icon = Icons.Rounded.Vibration,
                    title = s.haptics,
                    subtitle = "Subtle tactile clicks on marks & steppers",
                    checked = state.prefs.hapticsEnabled,
                    onCheckedChange = onHapticsChange
                )
                HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))

                SettingSwitchRow(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    title = s.sounds,
                    subtitle = "Low-volume soft audio cues (OFF by default)",
                    checked = state.prefs.soundsEnabled,
                    onCheckedChange = onSoundsChange
                )
            }
        }

        item(key = "dataCard") {
            MatteCard {
                Text("DATA & BACKUP", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = p.muted, letterSpacing = 0.8.sp)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onExportBackup,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, p.border)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = p.ink, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.backupJson, color = p.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, p.border)
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, tint = p.ink, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.restoreJson, color = p.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { showResetConfirm = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = p.err, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reset All Data / Start Fresh", color = p.err, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item(key = "privacyCard") {
            MatteCard(containerColor = p.okBg, borderColor = p.ok.copy(alpha = 0.35f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = p.ok, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.privacyTitle, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.ok)
                        Text(s.privacyBody, fontSize = 11.sp, color = p.ink, lineHeight = 16.sp)
                    }
                }
            }
        }

        item(key = "spacer") { AnimatedSheetSpacer(92.dp) }
    }

    if (showLangDialog) {
        MoreLanguagesDialog(
            selectedCode = state.prefs.languageCode,
            strings = s,
            onSelect = onLanguageChange,
            onDismiss = { showLangDialog = false }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = p.card,
            title = { Text("Start completely fresh?", fontWeight = FontWeight.Bold, color = p.ink) },
            text = { Text("This clears all saved services, logs, and receipts on this device so you can start again from ₹0. Export a JSON backup first if needed.", color = p.muted, fontSize = 13.sp) },
            confirmButton = {
                Button(
                    onClick = { showResetConfirm = false; onResetAllData() },
                    colors = ButtonDefaults.buttonColors(containerColor = p.err, contentColor = Color.White)
                ) { Text("Clear & Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(s.cancel, color = p.muted) }
            }
        )
    }

    if (showAddSheet) {
        ServiceEditorSheet(
            existing = editingService,
            existingRates = editingService?.let { svc -> state.rates.filter { it.serviceId == svc.id } }.orEmpty(),
            existingPauses = editingService?.let { svc -> state.pauses.filter { it.serviceId == svc.id } }.orEmpty(),
            todayIso = state.todayIso,
            langCode = state.prefs.languageCode,
            onSave = { name, sub, icon, eng, cyc, customDay, qty, unit, rate, effFrom, mask, alt, leaves, basis, weekendRate, vName, vPhone, pin ->
                onSaveService(
                    editingService?.id, name, sub, icon, eng, cyc, customDay,
                    qty, unit, rate, effFrom, mask, alt, leaves, basis, weekendRate,
                    vName, vPhone, pin
                )
                showAddSheet = false
                editingService = null
                onClearOpenNewService()
            },
            onAddRate = { eff, r -> editingService?.let { onAddRateHistory(it.id, eff, r) } },
            onDeleteRate = onDeleteRateHistory,
            onAddPause = { start, end, reason -> editingService?.let { onAddPause(it.id, start, end, reason) } },
            onDeletePause = onDeletePause,
            onArchive = {
                editingService?.let { onArchiveService(it.id) }
                showAddSheet = false
                editingService = null
                onClearOpenNewService()
            },
            onDismiss = {
                showAddSheet = false
                editingService = null
                onClearOpenNewService()
            }
        )
    }
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val p = LocalMattePalette.current
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = p.muted, modifier = Modifier.size(19.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.ink)
            Text(subtitle, fontSize = 11.sp, color = p.muted)
        }
        Text("Change", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.brand)
    }
}

@Composable
private fun SettingSwitchRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val p = LocalMattePalette.current
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = p.muted, modifier = Modifier.size(19.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.ink)
            Text(subtitle, fontSize = 11.sp, color = p.muted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = p.brand, checkedThumbColor = Color.White)
        )
    }
}

/**
 * Clean, calm, progressive-disclosure Service Editor:
 * - Upfront ONLY: Service Type, Name, Price (blank when new!), Smart Unit/Qty tap chips (ZERO keyboard!), Billing Rule.
 * - Switching Service Type auto-updates engine, unit & default qty (never keeps Milk's "L" on Newspaper!).
 * - All power options tucked inside expandable "Advanced Options" (closed by default).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServiceEditorSheet(
    existing: ServiceEntity?,
    existingRates: List<RateHistoryEntity>,
    existingPauses: List<ServicePauseEntity>,
    todayIso: String,
    langCode: String,
    onSave: (
        name: String, subtitle: String, iconKey: String, engine: ServiceEngine,
        cycleType: BillingCycleType, customDay: Int, qty: Double, unit: String,
        rate: Double, effFrom: String, mask: Int, alt: Boolean, freeLeaves: Int,
        basis: DeductionBasis, weekendRate: Double?, vendorName: String,
        vendorPhone: String, pinWidget: Boolean
    ) -> Unit,
    onAddRate: (String, Double) -> Unit,
    onDeleteRate: (Long) -> Unit,
    onAddPause: (String, String, String) -> Unit,
    onDeletePause: (Long) -> Unit,
    onArchive: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalMattePalette.current
    val key = existing?.id ?: "new"

    var iconKey by remember(key) { mutableStateOf(existing?.iconKey ?: "milk") }
    var engine by remember(key) {
        mutableStateOf(runCatching { ServiceEngine.valueOf(existing?.engine ?: "QUANTITY") }.getOrDefault(ServiceEngine.QUANTITY))
    }
    var name by remember(key) { mutableStateOf(existing?.name.orEmpty()) }
    var subtitle by remember(key) { mutableStateOf(existing?.subtitle.orEmpty()) }
    var cycleType by remember(key) {
        mutableStateOf(runCatching { BillingCycleType.valueOf(existing?.billingCycleType ?: "ON_PAYMENT") }.getOrDefault(BillingCycleType.ON_PAYMENT))
    }
    var customDay by remember(key) { mutableIntStateOf(existing?.customCycleDay ?: 1) }

    val initRule = remember(key, iconKey, engine) { ServiceUnitRules.forIconKey(iconKey, engine) }
    var storedUnit by remember(key) { mutableStateOf(existing?.unitLabel ?: initRule.baseUnit) }
    var displayUnit by remember(key) {
        val q = existing?.defaultQty ?: initRule.defaultQty
        mutableStateOf(if (initRule.isLiquidLiterMl && q < 1.0) "mL" else (existing?.unitLabel ?: initRule.baseUnit))
    }
    var qty by remember(key) { mutableDoubleStateOf(existing?.defaultQty ?: initRule.defaultQty) }

    val latestRate = existingRates.maxByOrNull { it.effectiveFrom }?.rate ?: 0.0
    var rateText by remember(key) { mutableStateOf(if (latestRate > 0.0) BillingEngine.fmtNum(latestRate) else "") }
    var effDate by remember(key) { mutableStateOf(todayIso) }

    var showAdvanced by remember(key) { mutableStateOf(false) }
    var mask by remember(key) { mutableIntStateOf(existing?.scheduleMask ?: 127) }
    var altDays by remember(key) { mutableStateOf(existing?.alternateDays ?: false) }
    var freeLeaves by remember(key) { mutableStateOf((existing?.freeLeavesPerMonth ?: 0).toString()) }
    var basis by remember(key) {
        mutableStateOf(runCatching { DeductionBasis.valueOf(existing?.deductionBasis ?: "CALENDAR_DAYS") }.getOrDefault(DeductionBasis.CALENDAR_DAYS))
    }
    var weekendRate by remember(key) { mutableStateOf(existing?.weekendRateOverride?.let { BillingEngine.fmtNum(it) }.orEmpty()) }
    var vendorName by remember(key) { mutableStateOf(existing?.vendorName.orEmpty()) }
    var vendorPhone by remember(key) { mutableStateOf(existing?.vendorPhone.orEmpty()) }
    var pinWidget by remember(key) { mutableStateOf(existing?.pinnedToWidget ?: false) }
    var pauseStart by remember(key) { mutableStateOf(todayIso) }
    var pauseEnd by remember(key) { mutableStateOf(LocalDate.parse(todayIso).plusDays(2).toString()) }
    var pauseReason by remember(key) { mutableStateOf("") }

    val rule = remember(iconKey, engine) { ServiceUnitRules.forIconKey(iconKey, engine) }

    fun applyTemplateDefaults(newKey: String) {
        val prevTpl = HouseholdTemplates.byKey(iconKey)
        val tpl = HouseholdTemplates.byKey(newKey)
        iconKey = newKey
        val newEngine = tpl?.engine ?: ServiceEngine.QUANTITY
        engine = newEngine
        val newRule = ServiceUnitRules.forIconKey(newKey, newEngine)
        storedUnit = newRule.baseUnit
        displayUnit = newRule.baseUnit
        qty = newRule.defaultQty
        freeLeaves = (tpl?.freeLeaves ?: 0).toString()
        // Auto-fill clean service name if adding a new service and field is blank or matches old template
        if (existing == null && (name.isBlank() || name == prevTpl?.nameEn || name == prevTpl?.nameHi)) {
            name = if (tpl != null) (if (langCode == "hi") tpl.nameHi else tpl.nameEn) else ""
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = p.card,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(if (existing == null) "Add Service" else "Edit ${existing.name}", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = p.ink)

            // 1. Service Type Picker (icon + name; changing auto-updates units & defaults!)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Service Type", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.muted)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ServiceUnitRules.allIconKeys.forEach { k ->
                        val tpl = HouseholdTemplates.byKey(k)
                        val lbl = if (tpl != null) (if (langCode == "hi") tpl.nameHi else tpl.nameEn) else "Custom"
                        val active = iconKey == k
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) p.brandBg else p.elev)
                                .border(if (active) 1.5.dp else 1.dp, if (active) p.brand else p.border, RoundedCornerShape(14.dp))
                                .clickable { applyTemplateDefaults(k) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            ServiceGlyph(k, size = 34.dp, tint = if (active) p.brand else p.ink)
                            Spacer(Modifier.height(3.dp))
                            Text(lbl, fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, color = p.ink, maxLines = 1)
                        }
                    }
                }
            }

            // 2. Service Name
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Service Name") },
                placeholder = { Text("e.g. Milk, Newspaper, Maid") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // 3. Price (empty by default when new — never guesses ₹60!)
            OutlinedTextField(
                value = rateText,
                onValueChange = { rateText = it },
                label = { Text(rule.rateLabel(storedUnit)) },
                placeholder = { Text("Enter your rate") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // 4. Smart Unit & Default Quantity — TAP PILLS ONLY (NO KEYBOARD!)
            if (rule.showQuantity) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (rule.isLiquidLiterMl) "Unit (L / mL)" else "Unit",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.muted
                    )
                    if (rule.unitOptions.size == 1) {
                        StatusPill("Unit: ${rule.unitOptions.first()}", p.ink, p.elev)
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rule.unitOptions.forEach { u ->
                                val selected = if (rule.isLiquidLiterMl) displayUnit == u else storedUnit == u
                                MatteChip(
                                    label = u,
                                    selected = selected,
                                    onClick = {
                                        if (rule.isLiquidLiterMl) {
                                            displayUnit = u
                                            storedUnit = "L" // Rate always stays per 1 L!
                                            qty = if (u == "mL" && qty >= 1.5) 0.5 else qty.coerceAtLeast(0.25)
                                        } else {
                                            storedUnit = u
                                            displayUnit = u
                                            qty = ServiceUnitRules.presetsForUnit(rule, u).firstOrNull() ?: 1.0
                                        }
                                    },
                                    accentSelected = true
                                )
                            }
                        }
                    }

                    val activeUnit = if (rule.isLiquidLiterMl) displayUnit else storedUnit
                    val presets = ServiceUnitRules.presetsForUnit(rule, activeUnit)
                    val step = ServiceUnitRules.stepForUnit(rule, activeUnit)
                    val minVal = ServiceUnitRules.minForUnit(rule, activeUnit)

                    Text("Default Daily Quantity", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.muted)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.forEach { preset ->
                            val lbl = if (rule.isLiquidLiterMl && activeUnit == "mL") "${(preset * 1000).roundToInt()} mL"
                            else if (rule.isLiquidLiterMl) "${BillingEngine.fmtQty(preset)} L"
                            else BillingEngine.fmtQty(preset)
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
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(p.elev)
                                .border(1.dp, p.border, CircleShape)
                                .clickable { qty = (qty - step).coerceAtLeast(minVal) },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = p.ink) }
                        val qtyLabel = if (rule.isLiquidLiterMl && activeUnit == "mL") {
                            "${(qty * 1000).roundToInt()} mL (${BillingEngine.fmtQty(qty)} L)"
                        } else {
                            BillingEngine.fmtQtyWithUnit(qty, storedUnit)
                        }
                        Text(qtyLabel, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.ink)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(p.elev)
                                .border(1.dp, p.border, CircleShape)
                                .clickable { qty = (qty + step).coerceAtMost(50.0) },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = p.ink) }
                    }
                }
            }

            // 5. Simple Billing Rule
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("When do you close this bill?", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.muted)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BillingCycleType.entries.forEach { c ->
                        MatteChip(c.label, cycleType == c, { cycleType = c }, modifier = Modifier.weight(1f))
                    }
                }
                if (cycleType == BillingCycleType.CUSTOM_DAY) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Billing Day of Month", fontSize = 13.sp, color = p.ink)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                Modifier.size(38.dp).clip(CircleShape).background(p.elev).clickable { customDay = (customDay - 1).coerceAtLeast(1) },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Rounded.Remove, contentDescription = null, tint = p.ink, modifier = Modifier.size(16.dp)) }
                            Text("$customDay", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.ink)
                            Box(
                                Modifier.size(38.dp).clip(CircleShape).background(p.elev).clickable { customDay = (customDay + 1).coerceAtMost(28) },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Rounded.Add, contentDescription = null, tint = p.ink, modifier = Modifier.size(16.dp)) }
                        }
                    }
                }
            }

            // Expandable Advanced Options (collapsed by default — zero clutter!)
            MatteCard(
                containerColor = p.elev,
                onClick = { showAdvanced = !showAdvanced }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Advanced Options", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.ink)
                        Text("Schedule, vendor phone, leaves, rate history & pauses", fontSize = 11.sp, color = p.muted)
                    }
                    Icon(
                        if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = p.muted
                    )
                }
            }

            AnimatedVisibility(visible = showAdvanced) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it },
                        label = { Text("Note / Subtitle (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Tracking Mode", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.muted)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ServiceEngine.entries.forEach { e ->
                            MatteChip(e.label, engine == e, {
                                engine = e
                                if (e == ServiceEngine.MONTHLY) storedUnit = "mo"
                                else if (storedUnit == "mo") storedUnit = ServiceUnitRules.forIconKey(iconKey, e).baseUnit
                            }, modifier = Modifier.weight(1f), accentSelected = true)
                        }
                    }

                    if (engine == ServiceEngine.MONTHLY) {
                        OutlinedTextField(
                            value = freeLeaves,
                            onValueChange = { freeLeaves = it },
                            label = { Text("Free Leaves per Month") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DeductionBasis.entries.forEach { b ->
                                MatteChip(b.label, basis == b, { basis = b }, modifier = Modifier.weight(1f))
                            }
                        }
                    } else if (engine == ServiceEngine.QUANTITY) {
                        Text("Delivery Days", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.muted)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { idx, d ->
                                val bit = 1 shl idx
                                val on = (mask and bit) != 0
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (on) p.ink else p.elev)
                                        .border(1.dp, if (on) p.ink else p.border, CircleShape)
                                        .clickable {
                                            val next = mask xor bit
                                            if (next != 0) mask = next
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(d, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (on) p.bg else p.muted)
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Alternate Days (every 2nd day)", fontSize = 13.sp, color = p.ink)
                            Switch(checked = altDays, onCheckedChange = { altDays = it })
                        }
                        OutlinedTextField(
                            value = weekendRate,
                            onValueChange = { weekendRate = it },
                            label = { Text("Sunday Price Override (optional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    HorizontalDivider(color = p.border)
                    Text("Vendor Contact (Call Only)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.muted)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = vendorName, onValueChange = { vendorName = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = vendorPhone, onValueChange = { vendorPhone = it }, label = { Text("Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.weight(1f))
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Pin to Home-Screen Widget", fontSize = 13.sp, color = p.ink)
                        Switch(checked = pinWidget, onCheckedChange = { pinWidget = it })
                    }

                    if (existing != null) {
                        HorizontalDivider(color = p.border)
                        OutlinedTextField(value = effDate, onValueChange = { effDate = it }, label = { Text("Price Effective Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Text("Price History", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.ink)
                        existingRates.forEach { rh ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${rh.effectiveFrom} → ₹${BillingEngine.fmtNum(rh.rate)}", fontSize = 12.sp, color = p.muted)
                                if (existingRates.size > 1) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = p.err, modifier = Modifier.size(18.dp).clickable { onDeleteRate(rh.id) })
                                }
                            }
                        }
                        TextButton(onClick = { onAddRate(effDate, rateText.toDoubleOrNull() ?: latestRate) }) {
                            Text("+ Save Price from $effDate", fontSize = 12.sp, color = p.brand, fontWeight = FontWeight.Bold)
                        }

                        HorizontalDivider(color = p.border)
                        Text("Service Pauses", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.ink)
                        existingPauses.forEach { ps ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${ps.startDate} → ${ps.endDate} ${if (ps.reason.isNotBlank()) "(${ps.reason})" else ""}", fontSize = 12.sp, color = p.muted)
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete pause", tint = p.err, modifier = Modifier.size(18.dp).clickable { onDeletePause(ps.id) })
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(value = pauseStart, onValueChange = { pauseStart = it }, label = { Text("Start") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = pauseEnd, onValueChange = { pauseEnd = it }, label = { Text("End") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = pauseReason, onValueChange = { pauseReason = it }, label = { Text("Reason (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        TextButton(onClick = { onAddPause(pauseStart, pauseEnd, pauseReason); pauseReason = "" }) {
                            Text("+ Add Pause Dates", fontSize = 12.sp, color = p.brand, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (existing != null) {
                    OutlinedButton(
                        onClick = onArchive,
                        modifier = Modifier.height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, p.err.copy(alpha = 0.4f))
                    ) {
                        Icon(Icons.Rounded.Archive, contentDescription = "Archive", tint = p.err, modifier = Modifier.size(18.dp))
                    }
                }
                Button(
                    onClick = {
                        val finalName = name.trim().ifBlank {
                            HouseholdTemplates.byKey(iconKey)?.let { if (langCode == "hi") it.nameHi else it.nameEn } ?: "Service"
                        }
                        onSave(
                            finalName, subtitle, iconKey, engine, cycleType,
                            customDay,
                            qty,
                            if (rule.isLiquidLiterMl) "L" else storedUnit,
                            rateText.toDoubleOrNull() ?: 0.0,
                            effDate, mask, altDays,
                            freeLeaves.toIntOrNull() ?: 0,
                            basis,
                            weekendRate.toDoubleOrNull(),
                            vendorName, vendorPhone, pinWidget
                        )
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.brand, contentColor = Color.White)
                ) {
                    Text(if (existing == null) "Add Service" else "Save Changes", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
