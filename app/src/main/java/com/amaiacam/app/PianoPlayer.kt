package com.amaiacam.app

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper

/**
 * Plays nursery song melodies note by note on each tap.
 * Rotates through songs every time a song completes.
 */
class PianoPlayer {

    // Notes as DTMF tones mapped to musical scale degrees
    // We use AudioTrack-based sine wave generation for actual pitched notes
    private val handler = Handler(Looper.getMainLooper())
    private var noteIndex = 0
    private var songIndex = 0

    data class Note(val freq: Int, val emoji: String)

    // Frequencies in Hz for a C major scale
    private val C4 = 262; private val D4 = 294; private val E4 = 330
    private val F4 = 349; private val G4 = 392; private val A4 = 440
    private val B4 = 494; private val C5 = 523; private val D5 = 587
    private val E5 = 659; private val G5 = 784

    // Each song: list of (frequency, emoji shown on tap)
    private val songs = listOf(

        // Wheels on the Bus
        listOf(
            Note(G4,"🚌"), Note(G4,"🚌"), Note(G4,"🚌"),
            Note(E4,"🎵"), Note(G4,"🚌"), Note(A4,"🎶"),
            Note(A4,"🚌"), Note(A4,"🚌"), Note(G4,"🎵"),
            Note(G4,"🚌"), Note(E4,"🎶"), Note(G4,"🚌"),
            Note(D4,"🎵"), Note(D4,"🚌"), Note(G4,"🎶"),
            Note(G4,"🚌"), Note(G4,"🚌"), Note(E4,"🎵"),
            Note(G4,"🚌"), Note(A4,"🎶"), Note(A4,"🚌"),
            Note(A4,"🚌"), Note(G4,"🎵"), Note(G4,"🚌"),
            Note(E4,"🎶"), Note(D4,"🚌"), Note(G4,"🎵")
        ),

        // Twinkle Twinkle Little Star
        listOf(
            Note(C4,"⭐"), Note(C4,"⭐"), Note(G4,"🌟"),
            Note(G4,"✨"), Note(A4,"⭐"), Note(A4,"🌟"),
            Note(G4,"💫"), Note(F4,"⭐"), Note(F4,"✨"),
            Note(E4,"🌟"), Note(E4,"⭐"), Note(D4,"💫"),
            Note(D4,"✨"), Note(C4,"⭐"), Note(G4,"🌟"),
            Note(G4,"✨"), Note(F4,"⭐"), Note(F4,"🌟"),
            Note(E4,"💫"), Note(E4,"✨"), Note(D4,"⭐"),
            Note(G4,"🌟"), Note(G4,"✨"), Note(F4,"⭐"),
            Note(F4,"🌟"), Note(E4,"💫"), Note(E4,"✨"),
            Note(D4,"⭐"), Note(C4,"🌟"), Note(C4,"✨"),
            Note(G4,"⭐"), Note(G4,"🌟"), Note(A4,"💫"),
            Note(A4,"✨"), Note(G4,"⭐")
        ),

        // La Cucaracha
        listOf(
            Note(G4,"🪲"), Note(G4,"🪲"), Note(G4,"🪲"),
            Note(C5,"🎺"), Note(C5,"🎺"), Note(C5,"🎺"),
            Note(G4,"🪲"), Note(C5,"🎺"), Note(E5,"✨"),
            Note(G5,"🎉"), Note(G4,"🪲"), Note(G4,"🪲"),
            Note(G4,"🪲"), Note(C5,"🎺"), Note(C5,"🎺"),
            Note(C5,"🎺"), Note(G4,"🪲"), Note(C5,"🎺"),
            Note(E5,"✨"), Note(C5,"🎉")
        ),

        // Happy Birthday
        listOf(
            Note(C4,"🎂"), Note(C4,"🎂"), Note(D4,"🎈"),
            Note(C4,"🎂"), Note(F4,"🎁"), Note(E4,"🥳"),
            Note(C4,"🎂"), Note(C4,"🎂"), Note(D4,"🎈"),
            Note(C4,"🎂"), Note(G4,"🎁"), Note(F4,"🥳"),
            Note(C4,"🎂"), Note(C4,"🎂"), Note(C5,"🎈"),
            Note(A4,"🎂"), Note(F4,"🎁"), Note(E4,"🥳"),
            Note(D4,"🎂"), Note(A4,"🎂"), Note(A4,"🎈"),
            Note(G4,"🎂"), Note(F4,"🎁"), Note(C5,"🥳")
        ),

        // Humpty Dumpty
        listOf(
            Note(C4,"🥚"), Note(E4,"🥚"), Note(G4,"🧱"),
            Note(E4,"🥚"), Note(C4,"🏰"), Note(E4,"🥚"),
            Note(G4,"🧱"), Note(E4,"🥚"), Note(A4,"🏰"),
            Note(G4,"🥚"), Note(E4,"🧱"), Note(C4,"🥚"),
            Note(G4,"🏰"), Note(F4,"🥚"), Note(E4,"🧱"),
            Note(D4,"🥚"), Note(C4,"🏰")
        ),

        // Mary Had a Little Lamb
        listOf(
            Note(E4,"🐑"), Note(D4,"🐑"), Note(C4,"🐑"),
            Note(D4,"🐑"), Note(E4,"🐑"), Note(E4,"🐑"),
            Note(E4,"🐑"), Note(D4,"🐑"), Note(D4,"🐑"),
            Note(D4,"🐑"), Note(E4,"🐑"), Note(G4,"🐑"),
            Note(G4,"🐑"), Note(E4,"🐑"), Note(D4,"🐑"),
            Note(C4,"🐑"), Note(D4,"🐑"), Note(E4,"🐑"),
            Note(E4,"🐑"), Note(E4,"🐑"), Note(E4,"🐑"),
            Note(D4,"🐑"), Note(D4,"🐑"), Note(E4,"🐑"),
            Note(D4,"🐑"), Note(C4,"🐑")
        )
    )

    private var toneGen: ToneGenerator? = null

    fun init() {
        try {
            toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
        } catch (e: Exception) {
            // Device may not support ToneGenerator
        }
    }

    /**
     * Called on each screen tap. Returns the emoji for the current note.
     * Plays the note using AudioTrack for pitched sound.
     */
    fun nextNote(): String {
        val song = songs[songIndex]
        val note = song[noteIndex]

        playFrequency(note.freq)

        noteIndex++
        if (noteIndex >= song.size) {
            noteIndex = 0
            songIndex = (songIndex + 1) % songs.size
        }

        return note.emoji
    }

    private fun playFrequency(freqHz: Int) {
        Thread {
            try {
                val sampleRate = 44100
                val durationMs = 300
                val numSamples = sampleRate * durationMs / 1000
                val buffer = ShortArray(numSamples)
                val attackSamples = sampleRate * 20 / 1000  // 20ms attack
                val releaseSamples = sampleRate * 80 / 1000 // 80ms release

                for (i in 0 until numSamples) {
                    val angle = 2.0 * Math.PI * i * freqHz / sampleRate
                    var amplitude = 0.7
                    // Envelope: attack
                    if (i < attackSamples) amplitude *= i.toDouble() / attackSamples
                    // Envelope: release
                    val releaseStart = numSamples - releaseSamples
                    if (i > releaseStart) amplitude *= (numSamples - i).toDouble() / releaseSamples
                    buffer[i] = (amplitude * Short.MAX_VALUE * Math.sin(angle)).toInt().toShort()
                }

                val track = android.media.AudioTrack(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_GAME)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                    android.media.AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                    buffer.size * 2,
                    android.media.AudioTrack.MODE_STATIC,
                    android.media.AudioManager.AUDIO_SESSION_ID_GENERATE
                )
                track.write(buffer, 0, buffer.size)
                track.play()
                Thread.sleep(durationMs.toLong() + 100)
                track.stop()
                track.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }

    fun release() {
        toneGen?.release()
        toneGen = null
    }

    fun getCurrentSongName(): String {
        return when (songIndex) {
            0 -> "🚌 Wheels on the Bus"
            1 -> "⭐ Twinkle Twinkle"
            2 -> "🪲 La Cucaracha"
            3 -> "🎂 Happy Birthday"
            4 -> "🥚 Humpty Dumpty"
            5 -> "🐑 Mary Had a Little Lamb"
            else -> ""
        }
    }
}
