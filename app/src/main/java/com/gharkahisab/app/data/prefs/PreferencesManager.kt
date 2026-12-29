package com.gharkahisab.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gharkahisab.app.domain.model.BillingCycleType
import com.gharkahisab.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.hisabPrefs: DataStore<Preferences> by preferencesDataStore(name = "gharkahisab_prefs")

data class UserPrefs(
    val onboardingDone: Boolean = false,
    val languageCode: String = "en",
    val householdName: String = "My Home",
    val defaultCycleType: BillingCycleType = BillingCycleType.ON_PAYMENT,
    val monthlyBudget: Float = 8000f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appLockEnabled: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val holidayMode: Boolean = false,
    val blurUserOverride: Boolean? = null,
    val blurWarningAccepted: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val soundsEnabled: Boolean = false
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val ONBOARDING = booleanPreferencesKey("onboarding_done")
        val LANG = stringPreferencesKey("language_code")
        val HOUSE = stringPreferencesKey("household_name")
        val CYCLE = stringPreferencesKey("default_cycle_type")
        val BUDGET = floatPreferencesKey("monthly_budget")
        val THEME = stringPreferencesKey("theme_mode")
        val APP_LOCK = booleanPreferencesKey("app_lock_enabled")
        val REMINDER = booleanPreferencesKey("reminder_enabled")
        val REM_HOUR = intPreferencesKey("reminder_hour")
        val REM_MIN = intPreferencesKey("reminder_minute")
        val HOLIDAY = booleanPreferencesKey("holiday_mode")
        val BLUR_SET = booleanPreferencesKey("blur_override_set")
        val BLUR_VAL = booleanPreferencesKey("blur_override_value")
        val BLUR_ACK = booleanPreferencesKey("blur_warning_accepted")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val SOUNDS = booleanPreferencesKey("sounds_enabled")
    }

    val prefsFlow: Flow<UserPrefs> = context.hisabPrefs.data.map { p ->
        UserPrefs(
            onboardingDone = p[Keys.ONBOARDING] ?: false,
            languageCode = p[Keys.LANG] ?: "en",
            householdName = p[Keys.HOUSE] ?: "My Home",
            defaultCycleType = runCatching { BillingCycleType.valueOf(p[Keys.CYCLE] ?: "ON_PAYMENT") }.getOrDefault(BillingCycleType.ON_PAYMENT),
            monthlyBudget = (p[Keys.BUDGET] ?: 8000f).coerceAtLeast(500f),
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
            appLockEnabled = p[Keys.APP_LOCK] ?: false,
            reminderEnabled = p[Keys.REMINDER] ?: false,
            reminderHour = (p[Keys.REM_HOUR] ?: 8).coerceIn(0, 23),
            reminderMinute = (p[Keys.REM_MIN] ?: 0).coerceIn(0, 59),
            holidayMode = p[Keys.HOLIDAY] ?: false,
            blurUserOverride = if (p[Keys.BLUR_SET] == true) (p[Keys.BLUR_VAL] ?: false) else null,
            blurWarningAccepted = p[Keys.BLUR_ACK] ?: false,
            hapticsEnabled = p[Keys.HAPTICS] ?: true,
            soundsEnabled = p[Keys.SOUNDS] ?: false
        )
    }

    suspend fun snapshot(): UserPrefs = prefsFlow.first()
    suspend fun setOnboardingDone(done: Boolean) = context.hisabPrefs.edit { it[Keys.ONBOARDING] = done }
    suspend fun setLanguage(code: String) = context.hisabPrefs.edit { it[Keys.LANG] = code }
    suspend fun setHouseholdName(name: String) = context.hisabPrefs.edit { it[Keys.HOUSE] = name.trim().ifBlank { "My Home" } }
    suspend fun setDefaultCycle(type: BillingCycleType) = context.hisabPrefs.edit { it[Keys.CYCLE] = type.name }
    suspend fun setMonthlyBudget(budget: Float) = context.hisabPrefs.edit { it[Keys.BUDGET] = budget.coerceAtLeast(500f) }
    suspend fun setTheme(mode: ThemeMode) = context.hisabPrefs.edit { it[Keys.THEME] = mode.name }
    suspend fun setAppLock(enabled: Boolean) = context.hisabPrefs.edit { it[Keys.APP_LOCK] = enabled }
    suspend fun setReminder(enabled: Boolean, hour: Int, min: Int) = context.hisabPrefs.edit {
        it[Keys.REMINDER] = enabled; it[Keys.REM_HOUR] = hour.coerceIn(0, 23); it[Keys.REM_MIN] = min.coerceIn(0, 59)
    }
    suspend fun setHolidayMode(enabled: Boolean) = context.hisabPrefs.edit { it[Keys.HOLIDAY] = enabled }
    suspend fun setHaptics(enabled: Boolean) = context.hisabPrefs.edit { it[Keys.HAPTICS] = enabled }
    suspend fun setSounds(enabled: Boolean) = context.hisabPrefs.edit { it[Keys.SOUNDS] = enabled }
    suspend fun setBlurOverride(enabled: Boolean, warningAccepted: Boolean) = context.hisabPrefs.edit {
        it[Keys.BLUR_SET] = true; it[Keys.BLUR_VAL] = enabled
        if (warningAccepted) it[Keys.BLUR_ACK] = true
    }
}
