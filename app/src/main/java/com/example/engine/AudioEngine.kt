package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class WaveType { SQUARE, SAWTOOTH, TRIANGLE, SINE }

object AudioEngine {
    private const val SAMPLE_RATE = 22050
    private const val MASTER_GAIN = 0.22
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var enabled: Boolean = true

    fun tone(
        freq: Double,
        dur: Double,
        type: WaveType = WaveType.SQUARE,
        vol: Double = 0.12,
        slide: Double = 0.0
    ) {
        if (!enabled || dur <= 0.0) return
        playToneInternal(freq, dur, type, vol, slide)
    }

    private fun playToneInternal(
        freq: Double,
        dur: Double,
        type: WaveType,
        vol: Double,
        slide: Double
    ) {
        scope.launch {
            val total = max(1, (SAMPLE_RATE * dur).toInt())
            val samples = ShortArray(total)
            var phase = 0.0
            val targetFreq = if (slide > 0.0) max(20.0, freq * slide) else freq
            val ratio = targetFreq / max(20.0, freq)
            val decayK = ln(0.001 / max(0.001, vol))
            for (i in 0 until total) {
                val progress = i.toDouble() / total
                val curFreq = if (slide > 0.0) freq * ratio.pow(progress) else freq
                phase = (phase + curFreq / SAMPLE_RATE) % 1.0
                val wave = when (type) {
                    WaveType.SINE -> sin(2.0 * PI * phase)
                    WaveType.SQUARE -> if (phase < 0.5) 1.0 else -1.0
                    WaveType.SAWTOOTH -> 2.0 * phase - 1.0
                    WaveType.TRIANGLE -> 4.0 * kotlin.math.abs(phase - 0.5) - 1.0
                }
                val env = vol * kotlin.math.exp(decayK * progress)
                val s = (wave * env * MASTER_GAIN * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                samples[i] = s.toShort()
            }
            writeAudioTrack(samples)
        }
    }

    fun noise(dur: Double = 0.1, vol: Double = 0.08) {
        if (!enabled || dur <= 0.0) return
        scope.launch {
            val total = max(1, (SAMPLE_RATE * dur).toInt())
            val samples = ShortArray(total)
            for (i in 0 until total) {
                val env = 1.0 - i.toDouble() / total
                val n = (Random.nextDouble() * 2.0 - 1.0) * env * vol * MASTER_GAIN
                samples[i] = (n * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            writeAudioTrack(samples)
        }
    }

    private fun writeAudioTrack(samples: ShortArray) {
        try {
            val byteSize = samples.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(max(byteSize, 2048))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = (samples.size * 1000L / SAMPLE_RATE) + 40L
            Thread.sleep(sleepMs)
            track.stop()
            track.release()
        } catch (_: Throwable) {
        }
    }

    fun clang() {
        playToneInternal(880.0, 0.08, WaveType.SQUARE, 0.12, 0.5)
        noise(0.05, 0.06)
    }

    fun zap() {
        playToneInternal(1400.0, 0.07, WaveType.SAWTOOTH, 0.08, 0.4)
    }

    private var lastShootMs = 0L
    fun shoot() {
        val now = System.currentTimeMillis()
        if (now - lastShootMs < 45L) return
        lastShootMs = now
        playToneInternal(660.0, 0.04, WaveType.SQUARE, 0.03, 0.7)
    }

    fun hit() {
        playToneInternal(220.0, 0.05, WaveType.TRIANGLE, 0.06, 0.5)
    }

    fun bassDrop() {
        playToneInternal(110.0, 0.9, WaveType.SINE, 0.32, 0.1)
        playToneInternal(55.0, 1.2, WaveType.SINE, 0.28, 0.1)
    }

    fun crtJingle() {
        val notes = listOf(523.25, 659.25, 783.99, 1046.5)
        scope.launch {
            notes.forEachIndexed { idx, n ->
                if (idx > 0) delay(120L)
                playToneInternal(n, 0.12, WaveType.SQUARE, 0.1, 1.0)
            }
            delay(120L)
            noise(0.15, 0.04)
        }
    }

    fun fanfare() {
        val notes = listOf(392.0, 523.0, 659.0, 784.0)
        scope.launch {
            notes.forEachIndexed { idx, n ->
                if (idx > 0) delay(80L)
                playToneInternal(n, 0.14, WaveType.TRIANGLE, 0.09, 1.0)
            }
        }
    }

    fun alarm() {
        playToneInternal(300.0, 0.3, WaveType.SAWTOOTH, 0.08, 0.5)
    }

    fun gateGood() {
        playToneInternal(1000.0, 0.09, WaveType.TRIANGLE, 0.09, 1.5)
    }

    fun gateBad() {
        playToneInternal(180.0, 0.14, WaveType.SAWTOOTH, 0.1, 0.4)
    }
}
