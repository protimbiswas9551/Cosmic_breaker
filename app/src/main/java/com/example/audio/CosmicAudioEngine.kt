package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SoundEffect {
    BUTTON_TAP,
    STAR_COLLECT,
    CRYSTAL_COLLECT,
    COIN_COLLECT,
    POWERUP_ACTIVATE,
    LASER_SHOOT,
    SPREAD_SHOOT,
    ENERGY_BLAST_SHOOT,
    MISSILE_LAUNCH,
    ASTEROID_HIT,
    ASTEROID_DESTROY,
    SHIELD_DEFLECT,
    BOSS_WARNING,
    BOSS_DEFEAT,
    EXPLOSION,
    SHIP_UNLOCK
}

interface AudioController {
    fun setMusicEnabled(enabled: Boolean)
    fun setSfxEnabled(enabled: Boolean)
    fun setEngineActive(active: Boolean)
    fun setAppForeground(inForeground: Boolean)
    fun playSfx(effect: SoundEffect)
    fun release()
}

/**
 * Procedural PCM synthesizer for futuristic background music, engine thrusters, weapons, and boss SFX.
 */
class CosmicAudioEngine : AudioController {

    private companion object {
        const val SAMPLE_RATE = 22050
        const val CHUNK_SAMPLES = 512
    }

    private data class ActiveTone(
        val samples: FloatArray,
        var cursor: Int = 0
    )

    @Volatile
    private var musicEnabled = true

    @Volatile
    private var sfxEnabled = true

    @Volatile
    private var engineActive = false

    @Volatile
    private var inForeground = true

    @Volatile
    private var running = true

    private val pendingTones = ConcurrentLinkedQueue<ActiveTone>()
    private val activeTones = ArrayList<ActiveTone>(24)
    private val sfxLibrary: Map<SoundEffect, FloatArray> = SoundEffect.entries.associateWith {
        synthesizeSfx(it)
    }

    private var mixerThread: Thread? = null

    init {
        startMixerThread()
    }

    private fun startMixerThread() {
        mixerThread = Thread({
            var audioTrack: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(CHUNK_SAMPLES * 4)

                audioTrack = AudioTrack.Builder()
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
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                audioTrack.play()

                val pcmBuffer = ShortArray(CHUNK_SAMPLES)
                var sampleIndex = 0L
                var engineGain = 0f
                var engineLowPhase = 0.0
                var engineMidPhase = 0.0
                var lastNoise = 0f

                val bassNotes = doubleArrayOf(110.0, 87.31, 130.81, 98.0)
                val arpNotes = arrayOf(
                    doubleArrayOf(440.0, 523.25, 659.25, 880.0),
                    doubleArrayOf(349.23, 440.0, 523.25, 698.46),
                    doubleArrayOf(523.25, 659.25, 783.99, 1046.5),
                    doubleArrayOf(392.0, 493.88, 587.33, 783.99)
                )

                while (running) {
                    if (!inForeground) {
                        Thread.sleep(60)
                        continue
                    }

                    while (true) {
                        val next = pendingTones.poll() ?: break
                        if (activeTones.size < 24) {
                            activeTones.add(next)
                        }
                    }

                    val targetEngineGain = if (sfxEnabled && engineActive) 0.10f else 0f

                    for (i in 0 until CHUNK_SAMPLES) {
                        var mix = 0f

                        if (musicEnabled) {
                            val sec = sampleIndex.toDouble() / SAMPLE_RATE
                            val beatPos = sec * 2.0
                            val barIndex = ((beatPos / 8.0).toInt()) % 4
                            val stepInBar = ((beatPos * 2.0).toInt()) % 16
                            val stepFrac = (beatPos * 2.0) - (beatPos * 2.0).toInt()

                            val bassFreq = bassNotes[barIndex]
                            val padEnv = 0.55 + 0.45 * sin(2.0 * PI * sec * 0.25)
                            val pad = (sin(2.0 * PI * bassFreq * sec) * 0.6 +
                                sin(2.0 * PI * bassFreq * 2.0 * sec) * 0.25) * padEnv * 0.085

                            val arpFreq = arpNotes[barIndex][stepInBar % 4]
                            val arpEnv = exp(-stepFrac * 5.5)
                            val arp = sin(2.0 * PI * arpFreq * sec) * arpEnv * 0.055
                            val shimmer = sin(2.0 * PI * (arpFreq * 1.5) * sec) * arpEnv * 0.018

                            mix += (pad + arp + shimmer).toFloat()
                        }

                        engineGain += (targetEngineGain - engineGain) * 0.0025f
                        if (engineGain > 0.001f) {
                            engineLowPhase += 2.0 * PI * 68.0 / SAMPLE_RATE
                            engineMidPhase += 2.0 * PI * 136.0 / SAMPLE_RATE
                            if (engineLowPhase > 2.0 * PI) engineLowPhase -= 2.0 * PI
                            if (engineMidPhase > 2.0 * PI) engineMidPhase -= 2.0 * PI

                            val rawNoise = (Random.nextFloat() * 2f - 1f)
                            lastNoise = lastNoise * 0.85f + rawNoise * 0.15f
                            val rumble = (sin(engineLowPhase) * 0.55 + sin(engineMidPhase) * 0.25 + lastNoise * 0.45).toFloat()
                            mix += rumble * engineGain
                        }

                        if (activeTones.isNotEmpty()) {
                            var idx = activeTones.size - 1
                            while (idx >= 0) {
                                val tone = activeTones[idx]
                                if (tone.cursor < tone.samples.size) {
                                    mix += tone.samples[tone.cursor++]
                                } else {
                                    activeTones.removeAt(idx)
                                }
                                idx--
                            }
                        }

                        val clamped = mix.coerceIn(-0.92f, 0.92f)
                        pcmBuffer[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                        sampleIndex++
                    }

                    audioTrack.write(pcmBuffer, 0, CHUNK_SAMPLES)
                }
            } catch (_: Throwable) {
                // Gracefully no-op in headless/JVM test environments without audio hardware
            } finally {
                try {
                    audioTrack?.stop()
                    audioTrack?.release()
                } catch (_: Throwable) {
                }
            }
        }, "CosmicAudioMixer").apply {
            isDaemon = true
            start()
        }
    }

    override fun setMusicEnabled(enabled: Boolean) {
        musicEnabled = enabled
    }

    override fun setSfxEnabled(enabled: Boolean) {
        sfxEnabled = enabled
    }

    override fun setEngineActive(active: Boolean) {
        engineActive = active
    }

    override fun setAppForeground(inForeground: Boolean) {
        this.inForeground = inForeground
    }

    override fun playSfx(effect: SoundEffect) {
        if (!sfxEnabled || !inForeground) return
        val buffer = sfxLibrary[effect] ?: return
        pendingTones.offer(ActiveTone(buffer))
    }

    override fun release() {
        running = false
        mixerThread?.interrupt()
        mixerThread = null
    }

    private fun synthesizeSfx(effect: SoundEffect): FloatArray {
        return when (effect) {
            SoundEffect.BUTTON_TAP -> {
                val len = (SAMPLE_RATE * 0.075).toInt()
                FloatArray(len) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 48.0)
                    val freq = 720.0 + 480.0 * (i.toDouble() / len)
                    (sin(2.0 * PI * freq * t) * env * 0.24).toFloat()
                }
            }

            SoundEffect.STAR_COLLECT -> {
                val len = (SAMPLE_RATE * 0.22).toInt()
                FloatArray(len) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 14.0)
                    val freq = if (t < 0.08) 880.0 else 1318.5
                    val chime = sin(2.0 * PI * freq * t) + 0.4 * sin(2.0 * PI * freq * 2.0 * t)
                    (chime * env * 0.28).toFloat()
                }
            }

            SoundEffect.CRYSTAL_COLLECT -> {
                val len = (SAMPLE_RATE * 0.34).toInt()
                FloatArray(len) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 9.5)
                    val freq = when {
                        t < 0.09 -> 784.0
                        t < 0.18 -> 1046.5
                        else -> 1567.98
                    }
                    val tone = sin(2.0 * PI * freq * t) + 0.35 * sin(2.0 * PI * freq * 1.5 * t)
                    (tone * env * 0.30).toFloat()
                }
            }

            SoundEffect.COIN_COLLECT -> {
                val len = (SAMPLE_RATE * 0.20).toInt()
                FloatArray(len) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 15.0)
                    val freq = if (t < 0.065) 1174.66 else 1760.0
                    (sin(2.0 * PI * freq * t) * env * 0.26).toFloat()
                }
            }

            SoundEffect.POWERUP_ACTIVATE -> {
                val len = (SAMPLE_RATE * 0.42).toInt()
                FloatArray(len) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val p = i.toDouble() / len
                    val env = sin(PI * p) * exp(-t * 2.5)
                    val freq = 360.0 + 880.0 * p
                    val tone = sin(2.0 * PI * freq * t) + 0.5 * sin(2.0 * PI * freq * 1.5 * t)
                    (tone * env * 0.32).toFloat()
                }
            }

            SoundEffect.LASER_SHOOT -> {
                val len = (SAMPLE_RATE * 0.11).toInt()
                FloatArray(len) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val p = i.toDouble() / len
                    val env = exp(-t * 28.0)
                    val freq = 1480.0 - 1020.0 * p
                    val pulse = sin(2.0 * PI * freq * t) + 0.3 * sin(2.0 * PI * freq * 2.0 * t)
                    (pulse * env * 0.20).toFloat()
                }
            }

            SoundEffect.SPREAD_SHOOT -> {
                val len = (SAMPLE_RATE * 0.13).toInt()
                FloatArray(len) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val p = i.toDouble() / len
                    val env = exp(-t * 22.0)
                    val freq = 1220.0 - 780.0 * p
                    val pulse = sin(2.0 * PI * freq * t) + 0.4 * sin(2.0 * PI * (freq * 1.25) * t)
                    (pulse * env * 0.22).toFloat()
                }
            }

            SoundEffect.ENERGY_BLAST_SHOOT -> {
                val len = (SAMPLE_RATE * 0.18).toInt()
                FloatArray(len) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val p = i.toDouble() / len
                    val env = exp(-t * 15.0)
                    val freq = 960.0 - 720.0 * p
                    val pulse = sin(2.0 * PI * freq * t) + 0.45 * sin(2.0 * PI * (freq * 0.5) * t)
                    (pulse * env * 0.28).toFloat()
                }
            }

            SoundEffect.MISSILE_LAUNCH -> {
                val len = (SAMPLE_RATE * 0.20).toInt()
                var lp = 0f
                FloatArray(len) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val p = i.toDouble() / len
                    val env = exp(-t * 11.0)
                    val tone = sin(2.0 * PI * (340.0 + 480.0 * p) * t).toFloat()
                    val noise = (Random.nextFloat() * 2f - 1f)
                    lp = lp * 0.72f + noise * 0.28f
                    ((tone * 0.45f + lp * 0.55f) * env.toFloat() * 0.28f)
                }
            }

            SoundEffect.SHIELD_DEFLECT -> {
                val len = (SAMPLE_RATE * 0.24).toInt()
                FloatArray(len) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 16.0)
                    val freq = 620.0 - 260.0 * (i.toDouble() / len)
                    (sin(2.0 * PI * freq * t) * env * 0.34).toFloat()
                }
            }

            SoundEffect.ASTEROID_HIT -> {
                val len = (SAMPLE_RATE * 0.30).toInt()
                var lp = 0f
                FloatArray(len) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 14.0)
                    val freq = 180.0 - 110.0 * (i.toDouble() / len)
                    val thud = sin(2.0 * PI * freq * t).toFloat()
                    val noise = (Random.nextFloat() * 2f - 1f)
                    lp = lp * 0.7f + noise * 0.3f
                    ((thud * 0.65f + lp * 0.6f) * env.toFloat() * 0.48f)
                }
            }

            SoundEffect.ASTEROID_DESTROY -> {
                val len = (SAMPLE_RATE * 0.26).toInt()
                var lp = 0f
                FloatArray(len) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 12.0)
                    val sub = sin(2.0 * PI * (150.0 - 95.0 * (i.toDouble() / len)) * t).toFloat()
                    val noise = (Random.nextFloat() * 2f - 1f)
                    lp = lp * 0.72f + noise * 0.28f
                    ((sub * 0.55f + lp * 0.65f) * env.toFloat() * 0.36f)
                }
            }

            SoundEffect.BOSS_WARNING -> {
                val len = (SAMPLE_RATE * 0.45).toInt()
                FloatArray(len) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val pulse = if (((t * 6.0).toInt() % 2) == 0) 1.0 else 0.35
                    val freq = 440.0 + 180.0 * sin(2.0 * PI * t * 4.0)
                    (sin(2.0 * PI * freq * t) * pulse * 0.28).toFloat()
                }
            }

            SoundEffect.BOSS_DEFEAT -> {
                val len = (SAMPLE_RATE * 0.85).toInt()
                var lp = 0f
                FloatArray(len) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 3.6)
                    val sub = sin(2.0 * PI * (130.0 - 80.0 * (i.toDouble() / len)) * t).toFloat()
                    val fanfare = if (t > 0.25) sin(2.0 * PI * 523.25 * t).toFloat() * 0.28f else 0f
                    val noise = (Random.nextFloat() * 2f - 1f)
                    lp = lp * 0.78f + noise * 0.22f
                    ((sub * 0.55f + lp * 0.7f + fanfare) * env.toFloat() * 0.52f)
                }
            }

            SoundEffect.EXPLOSION -> {
                val len = (SAMPLE_RATE * 0.68).toInt()
                var lp = 0f
                FloatArray(len) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 5.2)
                    val sub = sin(2.0 * PI * (95.0 - 55.0 * (i.toDouble() / len)) * t).toFloat()
                    val noise = (Random.nextFloat() * 2f - 1f)
                    lp = lp * 0.78f + noise * 0.22f
                    ((sub * 0.55f + lp * 0.8f) * env.toFloat() * 0.58f)
                }
            }

            SoundEffect.SHIP_UNLOCK -> {
                val len = (SAMPLE_RATE * 0.46).toInt()
                FloatArray(len) { i ->
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 6.5)
                    val freq = when {
                        t < 0.10 -> 523.25
                        t < 0.20 -> 659.25
                        t < 0.30 -> 783.99
                        else -> 1046.50
                    }
                    val tone = sin(2.0 * PI * freq * t) + 0.4 * sin(2.0 * PI * freq * 1.5 * t)
                    (tone * env * 0.30).toFloat()
                }
            }
        }
    }
}
