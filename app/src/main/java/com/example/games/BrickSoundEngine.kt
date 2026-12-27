package com.example.games

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

enum class BrickSoundEffect {
    MOVE,
    ROTATE,
    FIRE,
    SCORE,
    LINE_CLEAR,
    HIT,
    LEVEL_UP,
    WIN,
    GAME_OVER,
    START,
    UI_CHIME
}

/**
 * Lag-free retro handheld 9999 Brick Game chiptune sound synthesizer.
 * Pre-synthesizes PCM square-wave buffers once and streams them through a single
 * reusable AudioTrack worker coroutine so rapid inputs never cause stutter, crackle,
 * or AudioTrack pool exhaustion.
 */
object BrickSoundEngine {
    private const val SAMPLE_RATE = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val queue = Channel<BrickSoundEffect>(
        capacity = 6,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var reducedVolumeForVoice: Boolean = false

    private val toneDefs: Map<BrickSoundEffect, List<Pair<Double, Int>>> = mapOf(
        BrickSoundEffect.MOVE to listOf(520.0 to 20),
        BrickSoundEffect.ROTATE to listOf(660.0 to 24, 880.0 to 24),
        BrickSoundEffect.FIRE to listOf(980.0 to 24, 520.0 to 30),
        BrickSoundEffect.SCORE to listOf(784.0 to 36, 1046.0 to 48),
        BrickSoundEffect.LINE_CLEAR to listOf(523.0 to 40, 659.0 to 40, 784.0 to 48, 1046.0 to 70),
        BrickSoundEffect.HIT to listOf(190.0 to 55, 120.0 to 60),
        BrickSoundEffect.LEVEL_UP to listOf(440.0 to 48, 554.0 to 48, 659.0 to 48, 880.0 to 90),
        BrickSoundEffect.WIN to listOf(523.0 to 60, 659.0 to 60, 784.0 to 60, 1046.0 to 135),
        BrickSoundEffect.GAME_OVER to listOf(440.0 to 95, 392.0 to 95, 330.0 to 95, 220.0 to 190),
        BrickSoundEffect.START to listOf(330.0 to 45, 440.0 to 45, 659.0 to 75),
        BrickSoundEffect.UI_CHIME to listOf(740.0 to 40, 988.0 to 70)
    )

    private val precomputedPcm: Map<BrickSoundEffect, ShortArray> by lazy {
        toneDefs.mapValues { (_, tones) -> synthesize(tones) }
    }

    private var workerTrack: AudioTrack? = null
    private var lastPlayedMs: Long = 0L

    init {
        scope.launch {
            for (effect in queue) {
                if (!soundEnabled) continue
                playBuffered(effect)
            }
        }
    }

    fun play(effect: BrickSoundEffect) {
        if (!soundEnabled) return
        val now = System.currentTimeMillis()
        // Throttle rapid MOVE ticks to keep audio snappy and avoid CPU spikes
        if (effect == BrickSoundEffect.MOVE && (now - lastPlayedMs) < 38L) return
        lastPlayedMs = now
        queue.trySend(effect)
    }

    private fun synthesize(tones: List<Pair<Double, Int>>): ShortArray {
        val totalSamples = tones.sumOf { (SAMPLE_RATE * it.second) / 1000 }
        if (totalSamples <= 0) return ShortArray(0)
        val buffer = ShortArray(totalSamples)
        var offset = 0
        for ((freqHz, durationMs) in tones) {
            val count = (SAMPLE_RATE * durationMs) / 1000
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE.toDouble()
                val s = sin(2.0 * PI * freqHz * t)
                val sq = if (s >= 0.0) 1.0 else -1.0
                val wave = sq * 0.65 + s * 0.35
                val fadeIn = if (i < 24) (i.toDouble() / 24.0).coerceIn(0.0, 1.0) else 1.0
                val fadeOut = if (i > count - 36) ((count - i).toDouble() / 36.0).coerceIn(0.0, 1.0) else 1.0
                val env = minOf(fadeIn, fadeOut)
                buffer[offset + i] = (wave * env * 17500.0).toInt().coerceIn(-32767, 32767).toShort()
            }
            offset += count
        }
        return buffer
    }

    private fun ensureTrack(): AudioTrack? {
        workerTrack?.let {
            if (it.state == AudioTrack.STATE_INITIALIZED) {
                if (it.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    runCatching { it.play() }
                }
                if (it.playState == AudioTrack.PLAYSTATE_PLAYING) return it
            }
        }
        runCatching { workerTrack?.release() }
        workerTrack = null
        return runCatching {
            val minBytes = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)
            AudioTrack.Builder()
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
                .setBufferSizeInBytes(minBytes.coerceAtLeast(4096))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
                .also { track ->
                    track.play()
                    workerTrack = track
                }
        }.getOrNull()
    }

    private fun playBuffered(effect: BrickSoundEffect) {
        val pcm = precomputedPcm[effect] ?: return
        if (pcm.isEmpty()) return
        runCatching {
            val track = ensureTrack() ?: return
            val vol = if (reducedVolumeForVoice) 0.25f else 1.0f
            track.setVolume(vol)
            if (track.playState != AudioTrack.PLAYSTATE_PLAYING) track.play()
            val written = track.write(pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING)
            if (written < 0) {
                runCatching { workerTrack?.release() }
                workerTrack = null
                ensureTrack()?.let { fresh ->
                    fresh.setVolume(vol)
                    fresh.write(pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING)
                }
            }
        }.onFailure {
            runCatching { workerTrack?.release() }
            workerTrack = null
        }
    }
}
