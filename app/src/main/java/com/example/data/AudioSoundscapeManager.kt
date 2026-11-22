package com.example.data

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.model.SoundscapeType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.exp
import kotlin.math.sin

class AudioSoundscapeManager {

    private var audioTrack: AudioTrack? = null
    private var synthJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var currentType: SoundscapeType = SoundscapeType.MUTE
    private var isPausedForLifecycle = false

    @Synchronized
    fun playSoundscape(type: SoundscapeType) {
        currentType = type
        stopInternal()
        if (type == SoundscapeType.MUTE || isPausedForLifecycle) return
        startInternal(type)
    }

    @Synchronized
    fun pauseForLifecycle() {
        isPausedForLifecycle = true
        stopInternal()
    }

    @Synchronized
    fun resumeForLifecycle() {
        if (!isPausedForLifecycle) return
        isPausedForLifecycle = false
        if (currentType != SoundscapeType.MUTE) {
            startInternal(currentType)
        }
    }

    private fun startInternal(type: SoundscapeType) {
        val sampleRate = 22050
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) return
        val bufferSize = minBuf.coerceAtLeast(sampleRate)

        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack = track
            track.play()

            val pentatonicHz = doubleArrayOf(261.63, 293.66, 329.63, 392.00, 440.00, 523.25)

            synthJob = scope.launch {
                val buffer = ShortArray(1024)
                var phase1 = 0.0
                var phase2 = 0.0
                var phase3 = 0.0
                var lfoPhase = 0.0
                var lowPassState = 0.0f
                var lowPassState2 = 0.0f
                var crackleEnv = 0.0f
                var randomSeed = 987654321L
                var sampleCount = 0L
                val fadeSamples = (sampleRate * 0.6).toLong() // 600ms smooth fade-in

                while (isActive) {
                    for (i in buffer.indices) {
                        val fadeIn = if (sampleCount < fadeSamples) {
                            (sampleCount.toFloat() / fadeSamples.toFloat())
                        } else {
                            1.0f
                        }

                        val rawSample: Float = when (type) {
                            SoundscapeType.MUSEUM_HALL -> {
                                // Warm resonant A2 + E3 + A3 cathedral pad with gentle breathing LFO
                                phase1 += 2.0 * Math.PI * 110.0 / sampleRate
                                phase2 += 2.0 * Math.PI * 164.81 / sampleRate
                                phase3 += 2.0 * Math.PI * 220.0 / sampleRate
                                lfoPhase += 2.0 * Math.PI * 0.08 / sampleRate
                                val breath = (0.72 + 0.28 * sin(lfoPhase)).toFloat()
                                val pad = (sin(phase1) * 0.075 + sin(phase2) * 0.045 + sin(phase3) * 0.025).toFloat()
                                pad * breath
                            }
                            SoundscapeType.RAIN_SKYLIGHT -> {
                                // Soft two-stage low-pass filtered skylight rain (no harsh static)
                                randomSeed = (randomSeed * 1103515245L + 12345L) and 0x7fffffffL
                                val white = (randomSeed.toFloat() / 0x7fffffffL) * 2.0f - 1.0f
                                lowPassState += 0.14f * (white - lowPassState)
                                lowPassState2 += 0.22f * (lowPassState - lowPassState2)
                                lowPassState2 * 0.16f
                            }
                            SoundscapeType.GENTLE_PIANO -> {
                                // Soft evolving pentatonic harmonic chime notes with smooth exponential decay
                                val noteDurationSamples = sampleRate * 2 // 2 seconds per gentle note
                                val noteIndex = ((sampleCount / noteDurationSamples) % pentatonicHz.size).toInt()
                                val noteTimeSec = (sampleCount % noteDurationSamples).toDouble() / sampleRate
                                val freq = pentatonicHz[noteIndex]
                                phase1 += 2.0 * Math.PI * freq / sampleRate
                                phase2 += 2.0 * Math.PI * (freq * 2.0) / sampleRate
                                phase3 += 2.0 * Math.PI * (freq * 0.5) / sampleRate
                                val attack = (noteTimeSec / 0.04).coerceIn(0.0, 1.0)
                                val decay = exp(-noteTimeSec * 1.9)
                                val env = (attack * decay).toFloat()
                                val tone = (sin(phase1) * 0.10 + sin(phase2) * 0.025 + sin(phase3) * 0.045).toFloat()
                                tone * env
                            }
                            SoundscapeType.HEARTH_FIRE -> {
                                // Warm deep low-pass fireplace rumble + soft damped ember pops
                                randomSeed = (randomSeed * 1103515245L + 12345L) and 0x7fffffffL
                                val white = (randomSeed.toFloat() / 0x7fffffffL) * 2.0f - 1.0f
                                lowPassState += 0.045f * (white - lowPassState)
                                if ((randomSeed % 3200L) == 0L) {
                                    crackleEnv = 0.22f
                                }
                                crackleEnv *= 0.96f
                                (lowPassState * 0.22f) + (white * crackleEnv * 0.25f)
                            }
                            SoundscapeType.OCEAN_BREEZE -> {
                                // Low-pass filtered rolling coastal surf with slow dual-wave swell
                                lfoPhase += 2.0 * Math.PI * 0.11 / sampleRate
                                val swell = (0.35 + 0.65 * ((sin(lfoPhase) + 1.0) * 0.5)).toFloat()
                                randomSeed = (randomSeed * 1103515245L + 12345L) and 0x7fffffffL
                                val white = (randomSeed.toFloat() / 0x7fffffffL) * 2.0f - 1.0f
                                lowPassState += (0.04f + 0.10f * swell) * (white - lowPassState)
                                lowPassState * 0.20f * swell
                            }
                            SoundscapeType.MUTE -> 0.0f
                        }

                        val finalSample = (rawSample * fadeIn).coerceIn(-0.95f, 0.95f)
                        buffer[i] = (finalSample * 32767).toInt().toShort()
                        sampleCount++
                    }

                    if (!isActive) break
                    val written = try {
                        track.write(buffer, 0, buffer.size)
                    } catch (_: Exception) {
                        -1
                    }
                    if (written < 0) break
                }
            }
        } catch (_: Exception) {
            stopInternal()
        }
    }

    private fun stopInternal() {
        synthJob?.cancel()
        synthJob = null
        val track = audioTrack
        audioTrack = null
        if (track != null) {
            try {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                    track.flush()
                    track.stop()
                }
            } catch (_: Exception) {
                // ignore
            } finally {
                try {
                    track.release()
                } catch (_: Exception) {
                    // ignore
                }
            }
        }
    }

    @Synchronized
    fun stop() {
        currentType = SoundscapeType.MUTE
        stopInternal()
    }

    fun release() {
        stop()
        scope.cancel()
    }
}
