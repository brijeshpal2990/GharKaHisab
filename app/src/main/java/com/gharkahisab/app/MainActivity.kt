package com.gharkahisab.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gharkahisab.app.data.db.DailyLogEntity
import com.gharkahisab.app.data.db.ServiceEntity
import com.gharkahisab.app.domain.model.LogStatus
import com.gharkahisab.app.domain.model.ServiceEngine
import com.gharkahisab.app.motion.LocalMotionSettings
import com.gharkahisab.app.ui.calendar.CalendarScreen
import com.gharkahisab.app.ui.components.BlurWarningModal
import com.gharkahisab.app.ui.components.FloatingCapsuleDock
import com.gharkahisab.app.ui.components.GharLogoMark
import com.gharkahisab.app.ui.components.HisabTab
import com.gharkahisab.app.ui.components.UndoToastHost
import com.gharkahisab.app.ui.components.globalModalBlur
import com.gharkahisab.app.ui.onboarding.OnboardingScreen
import com.gharkahisab.app.ui.reports.ReportsScreen
import com.gharkahisab.app.ui.services.ServicesSettingsScreen
import com.gharkahisab.app.ui.theme.GharKaHisabTheme
import com.gharkahisab.app.ui.theme.LocalMattePalette
import com.gharkahisab.app.ui.today.QuickActionSheet
import com.gharkahisab.app.ui.today.QuickEditLogSheet
import com.gharkahisab.app.ui.today.TodayScreen

/**
 * MainActivity extends FragmentActivity so optional BiometricPrompt App Lock works natively.
 * OS screenshots are NEVER blocked (no FLAG_SECURE).
 */
class MainActivity : FragmentActivity() {
    private val vm: MainViewModel by viewModels()
    private val unlockedState = mutableStateOf(true)
    private var lockCheckedOnce = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val state by vm.uiState.collectAsStateWithLifecycle()
            val undoBanner by vm.undoBanner.collectAsStateWithLifecycle()

            LaunchedEffect(state.ready) {
                if (state.ready && !lockCheckedOnce) {
                    lockCheckedOnce = true
                    if (state.prefs.appLockEnabled && canUseDeviceLock()) {
                        unlockedState.value = false
                        promptUnlock()
                    }
                }
            }

            GharKaHisabTheme(themeMode = state.prefs.themeMode) {
                CompositionLocalProvider(LocalMotionSettings provides state.motionSettings) {
                    val unlocked = unlockedState.value
                    when {
                        !state.ready -> {
                            Box(
                                modifier = Modifier.fillMaxSize().background(LocalMattePalette.current.bg),
                                contentAlignment = Alignment.Center
                            ) {
                                GharLogoMark(size = 64.dp)
                            }
                        }
                        !unlocked -> {
                            AppLockGateScreen(onRetryUnlock = { promptUnlock() })
                        }
                        !state.prefs.onboardingDone -> {
                            OnboardingScreen(
                                initialLang = state.prefs.languageCode,
                                onLanguageChanged = { vm.setLanguage(it) },
                                onComplete = { lang, name, cycle, tpls ->
                                    vm.completeOnboarding(lang, name, cycle, tpls)
                                }
                            )
                        }
                        else -> {
                            MainLedgerHost(
                                state = state,
                                undoBanner = undoBanner,
                                vm = vm
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshTodayAndCatchUp()
    }

    private fun canUseDeviceLock(): Boolean {
        val mgr = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        return mgr.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun promptUnlock() {
        if (!canUseDeviceLock()) {
            unlockedState.value = true
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    unlockedState.value = true
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    // Stay locked until user taps Unlock again
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock GharKaHisab")
            .setSubtitle("Verify fingerprint or device PIN")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build()
        runCatching { prompt.authenticate(info) }.onFailure { unlockedState.value = true }
    }
}

@Composable
private fun AppLockGateScreen(onRetryUnlock: () -> Unit) {
    val p = LocalMattePalette.current
    Column(
        modifier = Modifier.fillMaxSize().background(p.bg).padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GharLogoMark(size = 76.dp)
        Spacer(Modifier.height(18.dp))
        Text("GharKaHisab Locked", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = p.ink)
        Spacer(Modifier.height(6.dp))
        Text("Tap below to verify with Fingerprint or PIN.", fontSize = 13.sp, color = p.muted)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onRetryUnlock,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = p.brand, contentColor = Color.White)
        ) {
            Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(8.dp))
            Text("Unlock", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MainLedgerHost(
    state: HisabUiState,
    undoBanner: UndoBanner?,
    vm: MainViewModel
) {
    val p = LocalMattePalette.current
    val motion = LocalMotionSettings.current

    var activeTab by remember { mutableStateOf(HisabTab.TODAY) }
    var showQuickActions by remember { mutableStateOf(false) }
    var quickEditTarget by remember { mutableStateOf<Triple<ServiceEntity, String, DailyLogEntity?>?>(null) }
    var showBlurWarning by remember { mutableStateOf(false) }
    var openSettleServiceId by remember { mutableStateOf<String?>(null) }
    var openNewService by remember { mutableStateOf(false) }

    val anyOverlay = showQuickActions || quickEditTarget != null || showBlurWarning

    Box(modifier = Modifier.fillMaxSize().background(p.bg)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .globalModalBlur(active = anyOverlay, radius = motion.modalBlurRadius)
        ) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn(tween(170)) togetherWith fadeOut(tween(130)) },
                label = "mainTab"
            ) { tab ->
                when (tab) {
                    HisabTab.TODAY -> TodayScreen(
                        state = state,
                        onToggleHoliday = { vm.toggleHolidayMode() },
                        onMarkAllDone = { vm.markAllDoneToday() },
                        onQuickMark = { svc, status ->
                            vm.markLogStatus(svc.id, state.todayIso, status)
                        },
                        onEditServiceLog = { svc, log ->
                            quickEditTarget = Triple(svc, state.todayIso, log)
                        }
                    )

                    HisabTab.CALENDAR -> CalendarScreen(
                        state = state,
                        onEditDayService = { svc, dateIso, log ->
                            quickEditTarget = Triple(svc, dateIso, log)
                        }
                    )

                    HisabTab.REPORTS -> ReportsScreen(
                        state = state,
                        openSettleServiceId = openSettleServiceId,
                        onClearOpenSettle = { openSettleServiceId = null },
                        onSettle = { svcId, day, inclToday, paid, mode, custom, note, proofUri ->
                            vm.settleCycle(svcId, day, inclToday, paid, mode, custom, note, proofUri)
                        },
                        onReopenLast = { vm.reopenLastCycle(it) },
                        onSharePdf = { vm.shareTicketPdf(it) },
                        onSavePng = { vm.saveTicketPng(it) }
                    )

                    HisabTab.SETTINGS -> ServicesSettingsScreen(
                        state = state,
                        openNewService = openNewService,
                        onClearOpenNewService = { openNewService = false },
                        onSaveService = { id, name, sub, icon, eng, cyc, cDay, qty, unit, rate, eff, mask, alt, leaves, basis, wkRate, vName, vPhone, pin ->
                            vm.saveService(id, name, sub, icon, eng, cyc, cDay, qty, unit, rate, eff, mask, alt, leaves, basis, wkRate, vName, vPhone, pin)
                        },
                        onAddRateHistory = { id, eff, rate -> vm.addRateHistory(id, eff, rate) },
                        onDeleteRateHistory = { vm.deleteRateHistory(it) },
                        onAddPause = { id, start, end, reason -> vm.addPause(id, start, end, reason) },
                        onDeletePause = { vm.deletePause(it) },
                        onArchiveService = { vm.archiveService(it, true) },
                        onPinWidget = { id, pin -> vm.togglePinToWidget(id, pin) },
                        onLanguageChange = { vm.setLanguage(it) },
                        onThemeChange = { vm.setTheme(it) },
                        onBudgetChange = { vm.setMonthlyBudget(it) },
                        onReminderChange = { en, h, m -> vm.setReminder(en, h, m) },
                        onAppLockChange = { vm.setAppLock(it) },
                        onRequestBlurToggle = { enabled ->
                            if (vm.shouldWarnBeforeEnablingBlur(enabled)) {
                                showBlurWarning = true
                            } else {
                                vm.setBlurEnabled(enabled)
                            }
                        },
                        onHapticsChange = { vm.setHapticsEnabled(it) },
                        onSoundsChange = { vm.setSoundsEnabled(it) },
                        onExportBackup = { vm.exportBackupJson() },
                        onRestoreBackup = { vm.restoreBackupFromUri(it) },
                        onResetAllData = { vm.resetAllData() }
                    )
                }
            }
        }

        // 4s Countdown Undo Toast above floating capsule dock
        UndoToastHost(
            banner = undoBanner,
            undoLabel = state.strings.undo,
            onUndo = { vm.triggerUndo() },
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 86.dp)
        )

        // Brand-new floating matte capsule dock + detached terracotta "+" orb
        FloatingCapsuleDock(
            activeTab = activeTab,
            strings = state.strings,
            onSelectTab = { activeTab = it },
            onQuickAdd = { showQuickActions = true },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showQuickActions) {
        QuickActionSheet(
            strings = state.strings,
            onAddOnDemand = {
                val target = state.services.firstOrNull { it.engine == ServiceEngine.ON_DEMAND.name } ?: state.services.firstOrNull()
                if (target != null) {
                    quickEditTarget = Triple(target, state.todayIso, state.logFor(target.id, state.todayIso))
                } else {
                    openNewService = true
                    activeTab = HisabTab.SETTINGS
                }
            },
            onRecordSettlement = {
                val target = state.services.firstOrNull()
                if (target != null) {
                    openSettleServiceId = target.id
                    activeTab = HisabTab.REPORTS
                }
            },
            onNewService = {
                openNewService = true
                activeTab = HisabTab.SETTINGS
            },
            onDismiss = { showQuickActions = false }
        )
    }

    quickEditTarget?.let { (svc, dateIso, existing) ->
        QuickEditLogSheet(
            service = svc,
            dateIso = dateIso,
            existingLog = existing,
            currentRate = state.currentRateFor(svc, dateIso),
            strings = state.strings,
            onSave = { status, qty, tag, note, proofUri ->
                vm.markLogStatus(svc.id, dateIso, status, qty, tag, note, proofUri)
            },
            onClear = { vm.deleteOpenLog(svc.id, dateIso) },
            onDismiss = { quickEditTarget = null }
        )
    }

    if (showBlurWarning) {
        BlurWarningModal(
            strings = state.strings,
            onCancel = { showBlurWarning = false },
            onConfirm = {
                showBlurWarning = false
                vm.setBlurEnabled(true, warningAccepted = true)
            }
        )
    }
}
