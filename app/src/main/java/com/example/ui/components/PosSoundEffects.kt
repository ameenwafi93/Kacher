package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import com.example.R
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object PosSoundEffects {
    private enum class EffectType(val rawResId: Int, val volume: Float) {
        BARCODE_BEEP(R.raw.sfx_barcode_beep, 1.0f),
        BARCODE_WARNING(R.raw.sfx_barcode_warning, 1.0f),
        ITEM_ADDED(R.raw.sfx_item_added, 1.0f),
        PAYMENT_SUCCESS(R.raw.sfx_payment_success, 1.0f),
        NAV_TAP(R.raw.sfx_nav_tap, 0.85f),
        CASHIER_OPEN(R.raw.sfx_cashier_open, 1.0f),
        CART_SWITCH(R.raw.sfx_cart_switch, 0.95f),
        ACTION_SUCCESS(R.raw.sfx_action_success, 1.0f),
        DELETE_ACTION(R.raw.sfx_delete_action, 0.90f),
    }

    private const val SAMPLE_RATE = 44100
    private val executor = Executors.newSingleThreadExecutor()
    private val initLock = Any()

    @Volatile
    private var soundPool: SoundPool? = null
    private val soundIds = ConcurrentHashMap<EffectType, Int>()
    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()

    private val barcodeBeepSamples: ShortArray by lazy { buildBarcodeBeep() }
    private val barcodeWarningSamples: ShortArray by lazy { buildBarcodeWarning() }
    private val itemAddedSamples: ShortArray by lazy { buildItemAddedPop() }
    private val paymentSuccessSamples: ShortArray by lazy { buildPaymentRegisterBell() }
    private val navTapSamples: ShortArray by lazy { buildNavTap() }
    private val cashierOpenSamples: ShortArray by lazy { buildCashierOpenChime() }
    private val cartSwitchSamples: ShortArray by lazy { buildCartSwitchClick() }
    private val actionSuccessSamples: ShortArray by lazy { buildActionSuccessChime() }
    private val deleteActionSamples: ShortArray by lazy { buildDeleteDrop() }

    @Volatile
    private var initStarted = false

    fun init(context: Context) {
        if (soundPool != null || initStarted) return
        val appContext = context.applicationContext
        synchronized(initLock) {
            if (soundPool != null || initStarted) return
            initStarted = true
        }
        executor.execute {
            synchronized(initLock) {
                if (soundPool != null) return@execute
                try {
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    val pool = SoundPool.Builder()
                        .setMaxStreams(6)
                        .setAudioAttributes(attrs)
                        .build()
                    pool.setOnLoadCompleteListener { _, sampleId, status ->
                        if (status == 0) {
                            loadedSoundIds.add(sampleId)
                        }
                    }
                    EffectType.entries.forEach { effect ->
                        val id = pool.load(appContext, effect.rawResId, 1)
                        if (id > 0) {
                            soundIds[effect] = id
                        }
                    }
                    soundPool = pool
                } catch (_: Throwable) {
                    initStarted = false
                }
            }
        }
    }

    fun playBarcodeBeep() = playEffect(EffectType.BARCODE_BEEP)

    fun playBarcodeWarning() = playEffect(EffectType.BARCODE_WARNING)

    fun playItemAdded() = playEffect(EffectType.ITEM_ADDED)

    fun playPaymentSuccess() = playEffect(EffectType.PAYMENT_SUCCESS)

    fun playNavTap() = playEffect(EffectType.NAV_TAP)

    fun playCashierOpen() = playEffect(EffectType.CASHIER_OPEN)

    fun playCartSwitch() = playEffect(EffectType.CART_SWITCH)

    fun playActionSuccess() = playEffect(EffectType.ACTION_SUCCESS)

    fun playDeleteAction() = playEffect(EffectType.DELETE_ACTION)

    private fun playEffect(effect: EffectType) {
        val pool = soundPool
        val id = soundIds[effect]
        if (pool != null && id != null && loadedSoundIds.contains(id)) {
            val streamId = try {
                pool.play(id, effect.volume, effect.volume, 1, 0, 1.0f)
            } catch (_: Throwable) {
                0
            }
            if (streamId != 0) return
        }

        // Reliable AudioTrack MODE_STREAM fallback if called before SoundPool completes loading
        val samples = when (effect) {
            EffectType.BARCODE_BEEP -> barcodeBeepSamples
            EffectType.BARCODE_WARNING -> barcodeWarningSamples
            EffectType.ITEM_ADDED -> itemAddedSamples
            EffectType.PAYMENT_SUCCESS -> paymentSuccessSamples
            EffectType.NAV_TAP -> navTapSamples
            EffectType.CASHIER_OPEN -> cashierOpenSamples
            EffectType.CART_SWITCH -> cartSwitchSamples
            EffectType.ACTION_SUCCESS -> actionSuccessSamples
            EffectType.DELETE_ACTION -> deleteActionSamples
        }
        playStreamFallback(samples, effect.volume)
    }

    private fun playStreamFallback(samples: ShortArray, volume: Float) {
        executor.execute {
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                )
                if (minBuf <= 0) return@execute
                // Append 180ms of trailing silence so virtual audio HALs drain the entire sound cleanly
                val tailSilenceSamples = (SAMPLE_RATE * 0.18).toInt()
                val padded = ShortArray(samples.size + tailSilenceSamples)
                samples.copyInto(padded)

                val bufferBytes = max(minBuf * 2, 8192)
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.setVolume(volume.coerceIn(0f, 1f))
                track.play()
                track.write(padded, 0, padded.size, AudioTrack.WRITE_BLOCKING)
                val totalMs = (padded.size * 1000L) / SAMPLE_RATE
                Thread.sleep(totalMs + 220L)
            } catch (_: Throwable) {
            } finally {
                try {
                    track?.stop()
                } catch (_: Throwable) {
                }
                try {
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun smoothWindow(index: Int, length: Int, fadeLen: Int): Double {
        if (length <= 0) return 0.0
        val fadeIn = if (index < fadeLen) 0.5 * (1.0 - cos(PI * index / fadeLen)) else 1.0
        val rem = length - 1 - index
        val fadeOut = if (rem < fadeLen) 0.5 * (1.0 - cos(PI * rem / fadeLen)) else 1.0
        return min(fadeIn, fadeOut).coerceIn(0.0, 1.0)
    }

    private fun buildBarcodeBeep(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 0.13).toInt()
        val fadeSamples = (SAMPLE_RATE * 0.01).toInt()
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = smoothWindow(i, totalSamples, fadeSamples)
            val wave = 0.78 * sin(2.0 * PI * 2349.32 * t) +
                0.16 * sin(2.0 * PI * 4698.64 * t) +
                0.06 * sin(2.0 * PI * 1174.66 * t)
            out[i] = (wave * env * 0.90 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun buildBarcodeWarning(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 0.32).toInt()
        val pulse1End = (SAMPLE_RATE * 0.125).toInt()
        val pulse2Start = (SAMPLE_RATE * 0.165).toInt()
        val fadeSamples = (SAMPLE_RATE * 0.01).toInt()
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val sampleVal = when {
                i < pulse1End -> {
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = smoothWindow(i, pulse1End, fadeSamples)
                    (0.76 * sin(2.0 * PI * 392.0 * t) + 0.24 * sin(2.0 * PI * 784.0 * t)) * env
                }
                i >= pulse2Start -> {
                    val localIdx = i - pulse2Start
                    val pulse2Len = totalSamples - pulse2Start
                    val t = localIdx.toDouble() / SAMPLE_RATE
                    val env = smoothWindow(localIdx, pulse2Len, fadeSamples)
                    (0.76 * sin(2.0 * PI * 293.66 * t) + 0.24 * sin(2.0 * PI * 587.33 * t)) * env
                }
                else -> 0.0
            }
            out[i] = (sampleVal * 0.92 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun buildItemAddedPop(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 0.14).toInt()
        val splitSample = (SAMPLE_RATE * 0.052).toInt()
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val sampleVal = if (i < splitSample) {
                val attack = min(1.0, i / (SAMPLE_RATE * 0.004))
                val decay = exp(-t * 24.0)
                (0.80 * sin(2.0 * PI * 783.99 * t) + 0.20 * sin(2.0 * PI * 1567.98 * t)) * attack * decay
            } else {
                val localT = (i - splitSample).toDouble() / SAMPLE_RATE
                val attack = min(1.0, (i - splitSample) / (SAMPLE_RATE * 0.004))
                val decay = exp(-localT * 20.0)
                (0.75 * sin(2.0 * PI * 1174.66 * t) + 0.25 * sin(2.0 * PI * 2349.32 * t)) * attack * decay
            }
            out[i] = (sampleVal * 0.92 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun buildPaymentRegisterBell(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 0.55).toInt()
        val note2Start = (SAMPLE_RATE * 0.085).toInt()
        val note3Start = (SAMPLE_RATE * 0.175).toInt()
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val n1 = (0.78 * sin(2.0 * PI * 880.0 * t) + 0.22 * sin(2.0 * PI * 1760.0 * t)) *
                min(1.0, i / (SAMPLE_RATE * 0.004)) * exp(-t * 12.0)

            val n2 = if (i >= note2Start) {
                val t2 = (i - note2Start).toDouble() / SAMPLE_RATE
                (0.74 * sin(2.0 * PI * 1108.73 * t2) + 0.26 * sin(2.0 * PI * 2217.46 * t2)) *
                    min(1.0, (i - note2Start) / (SAMPLE_RATE * 0.004)) * exp(-t2 * 10.5)
            } else 0.0

            val n3 = if (i >= note3Start) {
                val t3 = (i - note3Start).toDouble() / SAMPLE_RATE
                (0.68 * sin(2.0 * PI * 1318.51 * t3) +
                    0.22 * sin(2.0 * PI * 2637.02 * t3) +
                    0.10 * sin(2.0 * PI * 3951.07 * t3)) *
                    min(1.0, (i - note3Start) / (SAMPLE_RATE * 0.005)) * exp(-t3 * 6.5)
            } else 0.0

            val mixed = ((n1 * 0.52 + n2 * 0.60 + n3 * 0.88) * 0.92).coerceIn(-0.96, 0.96)
            out[i] = (mixed * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun buildNavTap(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 0.075).toInt()
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = min(1.0, i / (SAMPLE_RATE * 0.003))
            val decay = exp(-t * 42.0)
            val wave = 0.82 * sin(2.0 * PI * 740.0 * t) + 0.18 * sin(2.0 * PI * 1480.0 * t)
            out[i] = (wave * attack * decay * 0.65 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun buildCartSwitchClick(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 0.125).toInt()
        val s2 = (SAMPLE_RATE * 0.048).toInt()
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val n1 = if (i < (SAMPLE_RATE * 0.075).toInt()) {
                val att1 = min(1.0, i / (SAMPLE_RATE * 0.0025))
                val dec1 = exp(-t * 40.0)
                (0.76 * sin(2.0 * PI * 523.25 * t) + 0.24 * sin(2.0 * PI * 1046.5 * t)) * att1 * dec1
            } else 0.0
            val n2 = if (i >= s2) {
                val t2 = (i - s2).toDouble() / SAMPLE_RATE
                val att2 = min(1.0, (i - s2) / (SAMPLE_RATE * 0.0025))
                val dec2 = exp(-t2 * 30.0)
                (0.78 * sin(2.0 * PI * 698.46 * t2) + 0.22 * sin(2.0 * PI * 1396.92 * t2)) * att2 * dec2
            } else 0.0
            val mixed = ((n1 * 0.72 + n2 * 0.88) * 0.88).coerceIn(-0.95, 0.95)
            out[i] = (mixed * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun buildCashierOpenChime(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 0.38).toInt()
        val chimeStart = (SAMPLE_RATE * 0.042).toInt()
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE

            // 1. Tactile mechanical drawer latch snap (0 - 48 ms)
            val mech = if (i < (SAMPLE_RATE * 0.050).toInt()) {
                val att = min(1.0, i / (SAMPLE_RATE * 0.002))
                val dec = exp(-t * 85.0)
                (0.65 * sin(2.0 * PI * 320.0 * t) + 0.35 * sin(2.0 * PI * 1480.0 * t)) * att * dec
            } else 0.0

            // 2. Resonant crystal cash bell triad (C6, E6, G6)
            val chime = if (i >= chimeStart) {
                val ct = (i - chimeStart).toDouble() / SAMPLE_RATE
                val cAtt = min(1.0, (i - chimeStart) / (SAMPLE_RATE * 0.003))
                val f1 = 1046.50
                val n1 = (0.75 * sin(2.0 * PI * f1 * ct) + 0.25 * sin(2.0 * PI * f1 * 2 * ct)) * exp(-ct * 12.0)
                val f2 = 1318.51
                val n2 = (0.70 * sin(2.0 * PI * f2 * ct) + 0.30 * sin(2.0 * PI * f2 * 2 * ct)) * exp(-ct * 10.5)
                val f3 = 1567.98
                val n3 = (0.68 * sin(2.0 * PI * f3 * ct) + 0.22 * sin(2.0 * PI * f3 * 2 * ct) + 0.10 * sin(2.0 * PI * f3 * 3 * ct)) * exp(-ct * 8.5)
                (n1 * 0.42 + n2 * 0.45 + n3 * 0.85) * cAtt
            } else 0.0

            val mixed = ((mech * 0.70 + chime * 0.92) * 0.92).coerceIn(-0.96, 0.96)
            out[i] = (mixed * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun buildActionSuccessChime(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 0.30).toInt()
        val secondStart = (SAMPLE_RATE * 0.08).toInt()
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val n1 = sin(2.0 * PI * 659.25 * t) * min(1.0, i / (SAMPLE_RATE * 0.004)) * exp(-t * 14.0)
            val n2 = if (i >= secondStart) {
                val t2 = (i - secondStart).toDouble() / SAMPLE_RATE
                (0.76 * sin(2.0 * PI * 987.77 * t2) + 0.24 * sin(2.0 * PI * 1975.53 * t2)) *
                    min(1.0, (i - secondStart) / (SAMPLE_RATE * 0.004)) * exp(-t2 * 9.5)
            } else 0.0
            val mixed = ((n1 * 0.55 + n2 * 0.82) * 0.85).coerceIn(-0.95, 0.95)
            out[i] = (mixed * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun buildDeleteDrop(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 0.15).toInt()
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 440.0 - 180.0 * (i.toDouble() / totalSamples)
            val attack = min(1.0, i / (SAMPLE_RATE * 0.004))
            val decay = exp(-t * 20.0)
            val wave = 0.85 * sin(2.0 * PI * freq * t) + 0.15 * sin(2.0 * PI * freq * 2.0 * t)
            out[i] = (wave * attack * decay * 0.68 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
