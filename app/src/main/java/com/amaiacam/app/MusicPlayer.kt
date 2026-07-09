package com.amaiacam.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlin.math.sin
import kotlin.math.PI

/**
 * Generates and loops a soft lullaby melody programmatically.
 * No audio files needed — pure sine wave synthesis.
 */
class MusicPlayer {

    private var audioTrack: AudioTrack? = null
    private var playThread: Thread? = null
    @Volatile private var playing = false

    // Lullaby melody: Brahms' Lullaby (Wiegenlied) simplified
    // Pairs of (frequency Hz, duration in 16th notes)
    private val lullaby = listOf(
        // "Guten Abend, gut Nacht" simplified
        Pair(392, 2), Pair(392, 1), Pair(440, 1), // G G A
        Pair(392, 2), Pair(0, 1),                   // G rest
        Pair(349, 2), Pair(330, 1), Pair(294, 1),  // F E D
        Pair(262, 4), Pair(0, 2),                   // C rest
        Pair(294, 2), Pair(294, 1), Pair(349, 1),  // D D F
        Pair(294, 2), Pair(0, 1),                   // D rest
        Pair(262, 2), Pair(294, 1), Pair(330, 1),  // C D E
        Pair(392, 4), Pair(0, 2),                   // G rest
        Pair(392, 2), Pair(392, 1), Pair(440, 1),  // G G A
        Pair(392, 2), Pair(0, 1),                   // G rest
        Pair(523, 2), Pair(494, 1), Pair(440, 1),  // C5 B A
        Pair(392, 4), Pair(0, 2),                   // G rest
        Pair(440, 2), Pair(440, 1), Pair(494, 1),  // A A B
        Pair(440, 2), Pair(0, 1),                   // A rest
        Pair(392, 2), Pair(330, 2),                 // G E
        Pair(294, 4), Pair(0, 4)                    // D rest
    )

    fun start() {
        if (playing) return
        playing = true

        playThread = Thread {
            val sampleRate = 44100
            val unitDuration = 200 // ms per 16th note (moderately slow = lullaby tempo)

            while (playing) {
                for ((freq, units) in lullaby) {
                    if (!playing) break
                    val durationMs = unitDuration * units
                    val numSamples = sampleRate * durationMs / 1000
                    val buffer = ShortArray(numSamples)

                    if (freq > 0) {
                        val attackSamples = sampleRate * 30 / 1000
                        val releaseSamples = sampleRate * 60 / 1000
                        for (i in 0 until numSamples) {
                            val angle = 2.0 * PI * i * freq / sampleRate
                            // Soft tone: mix fundamental + gentle harmonics
                            var sample = sin(angle) * 0.6 + sin(2 * angle) * 0.2 + sin(3 * angle) * 0.1
                            // Envelope
                            var env = 1.0
                            if (i < attackSamples) env = i.toDouble() / attackSamples
                            val releaseStart = numSamples - releaseSamples
                            if (i > releaseStart) env = (numSamples - i).toDouble() / releaseSamples
                            buffer[i] = (sample * env * 0.35 * Short.MAX_VALUE).toInt().toShort()
                        }
                    }
                    // else buffer stays silent (rest)

                    try {
                        val track = AudioTrack(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build(),
                            AudioFormat.Builder()
                                .setSampleRate(sampleRate)
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build(),
                            buffer.size * 2,
                            AudioTrack.MODE_STATIC,
                            AudioManager.AUDIO_SESSION_ID_GENERATE
                        )
                        track.write(buffer, 0, buffer.size)
                        track.play()
                        Thread.sleep(durationMs.toLong())
                        track.stop()
                        track.release()
                    } catch (e: Exception) {
                        e.printStackTrace()
                        break
                    }
                }
            }
        }
        playThread?.start()
    }

    fun stop() {
        playing = false
        playThread?.interrupt()
        playThread = null
    }
}
