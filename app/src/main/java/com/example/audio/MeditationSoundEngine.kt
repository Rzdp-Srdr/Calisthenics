package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

class MeditationSoundEngine {
    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null

    fun startAmbientTone(scope: CoroutineScope) {
        if (playJob?.isActive == true) return
        playJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 22050
            val bufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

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
            try {
                track.play()
                val samples = ShortArray(bufferSize / 2)
                var phase1 = 0.0
                var phase2 = 0.0
                var lfoPhase = 0.0
                val freq1 = 174.0 // Soft grounding harmonic
                val freq2 = 261.63 // Gentle fifth interval
                while (isActive) {
                    for (i in samples.indices) {
                        val lfo = 0.55 + 0.45 * sin(lfoPhase)
                        val wave = (0.65 * sin(phase1) + 0.35 * sin(phase2)) * lfo * 0.14
                        samples[i] = (wave * Short.MAX_VALUE).toInt().toShort()
                        phase1 += 2.0 * PI * freq1 / sampleRate
                        phase2 += 2.0 * PI * freq2 / sampleRate
                        lfoPhase += 2.0 * PI * 0.12 / sampleRate
                        if (phase1 > 2.0 * PI) phase1 -= 2.0 * PI
                        if (phase2 > 2.0 * PI) phase2 -= 2.0 * PI
                        if (lfoPhase > 2.0 * PI) lfoPhase -= 2.0 * PI
                    }
                    track.write(samples, 0, samples.size)
                }
            } catch (_: Exception) {
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }
}
