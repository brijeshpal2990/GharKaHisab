package com.gharkahisab.app.motion

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Display
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gharkahisab.app.domain.model.DeviceTier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class DeviceCapabilities(
    val tier: DeviceTier,
    val totalRamGb: Float,
    val cpuCores: Int,
    val isLowRam: Boolean,
    val refreshRateHz: Float
)

object DeviceTierDetector {
    fun detect(context: Context): DeviceCapabilities = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val ramGb = mi.totalMem.toFloat() / (1024f * 1024f * 1024f)
        val lowRam = am.isLowRamDevice
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val hz = dm.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate ?: 60f
        val flagship = !lowRam && ((ramGb >= 7.2f && cores >= 8) || (ramGb >= 5.5f && hz >= 90f))
        DeviceCapabilities(if (flagship) DeviceTier.FLAGSHIP else DeviceTier.STANDARD_LOW, ramGb, cores, lowRam, hz)
    }.getOrElse {
        DeviceCapabilities(DeviceTier.STANDARD_LOW, 0f, 4, false, 60f)
    }
}

data class MotionSettings(
    val deviceTier: DeviceTier = DeviceTier.STANDARD_LOW,
    val blurEnabled: Boolean = false,
    val springEnabled: Boolean = false
) {
    val modalBlurRadius: Dp get() = if (blurEnabled) 9.dp else 0.dp
    fun <T> bouncySpring(): FiniteAnimationSpec<T> = if (springEnabled || blurEnabled) {
        spring(dampingRatio = 0.74f, stiffness = 340f)
    } else tween(170)
    fun <T> quickSpring(): FiniteAnimationSpec<T> = if (springEnabled || blurEnabled) {
        spring(dampingRatio = 0.76f, stiffness = 420f)
    } else tween(140)
}

val LocalMotionSettings = compositionLocalOf { MotionSettings() }

enum class TactileEvent { TICK, DOUBLE_TAP, DETENT, SETTLED, WARNING }

class HapticSoundManager(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(Dispatchers.Default)
    var hapticsEnabled: Boolean = true
    var soundsEnabled: Boolean = false

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }.getOrNull()

    fun trigger(event: TactileEvent) {
        if (hapticsEnabled) {
            runCatching {
                val vib = vibrator ?: return@runCatching
                if (!vib.hasVibrator()) return@runCatching
                val eff = when (event) {
                    TactileEvent.TICK -> VibrationEffect.createOneShot(12, 95)
                    TactileEvent.DOUBLE_TAP -> VibrationEffect.createWaveform(longArrayOf(0, 12, 48, 14), intArrayOf(0, 110, 0, 115), -1)
                    TactileEvent.DETENT -> VibrationEffect.createOneShot(6, 55)
                    TactileEvent.SETTLED -> VibrationEffect.createWaveform(longArrayOf(0, 18, 50, 26), intArrayOf(0, 95, 0, 145), -1)
                    TactileEvent.WARNING -> VibrationEffect.createWaveform(longArrayOf(0, 30, 42, 24), intArrayOf(0, 150, 0, 120), -1)
                }
                vib.vibrate(eff)
            }
        }
        if (soundsEnabled) {
            scope.launch {
                runCatching {
                    val sr = 22050
                    val (freq, ms, vol) = when (event) {
                        TactileEvent.TICK -> Triple(540.0, 24, 0.12)
                        TactileEvent.DOUBLE_TAP -> Triple(380.0, 38, 0.11)
                        TactileEvent.DETENT -> Triple(740.0, 14, 0.08)
                        TactileEvent.SETTLED -> Triple(640.0, 70, 0.15)
                        TactileEvent.WARNING -> Triple(200.0, 80, 0.15)
                    }
                    val n = (sr * ms / 1000.0).toInt().coerceAtLeast(100)
                    val pcm = ShortArray(n) { i ->
                        val t = i.toDouble() / sr
                        (sin(2.0 * PI * freq * t) * exp(-i.toDouble() / (n * 0.28)) * vol * Short.MAX_VALUE)
                            .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                        .setAudioFormat(AudioFormat.Builder().setSampleRate(sr).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                        .setBufferSizeInBytes(pcm.size * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    track.write(pcm, 0, pcm.size); track.play()
                    Thread.sleep((ms + 30).toLong())
                    track.release()
                }
            }
        }
    }
}
