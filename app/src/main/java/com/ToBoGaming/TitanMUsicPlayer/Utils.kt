package com.ToBoGaming.TitanMUsicPlayer

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.*

fun formatTime(ms: Long): String {
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%02d:%02d".format(min, sec)
}

/**
 * Synthesizes a short, "Neon/Titan" themed startup chime using AudioTrack.
 * This avoids the need for an external MP3 file while providing a high-tech feel.
 */
fun playStartupChime() {
    val sampleRate = 44100
    val durationSeconds = 2.5
    val numSamples = (durationSeconds * sampleRate).toInt()
    val samples = DoubleArray(numSamples)

    // Frequencies for a "Titan" power-up feel: G2 sweep to G3 chord
    val baseFreq = 98.0 // G2
    val chordFreqs = doubleArrayOf(196.0, 246.94, 293.66, 392.0) // G3, B3, D4, G4

    for (i in 0 until numSamples) {
        val t = i.toDouble() / sampleRate
        
        // 1. Initial Power-up Sweep (0s to 1s)
        if (t < 1.0) {
            val sweepFreq = baseFreq + (baseFreq * t)
            val envelope = t // Fade in
            samples[i] += sin(2.0 * PI * sweepFreq * t) * 0.4 * envelope
        }
        
        // 2. Chord Progression (Starts at 0.5s, peaks at 1.5s, fades out)
        if (t > 0.5) {
            val envelope = if (t < 1.5) {
                (t - 0.5) / 1.0 // Fade in over 1s
            } else {
                max(0.0, 1.0 - (t - 1.5) / 1.0) // Fade out over 1s
            }
            
            for (f in chordFreqs) {
                samples[i] += sin(2.0 * PI * f * t) * 0.2 * envelope
            }
        }
        
        // 3. Sub-bass layer (0.5s to 2s)
        if (t in 0.5..2.0) {
            val subEnv = if (t < 1.0) (t - 0.5) / 0.5 else 1.0 - (t - 1.0) / 1.0
            samples[i] += sin(2.0 * PI * 49.0 * t) * 0.3 * subEnv
        }
    }

    val buffer = ShortArray(numSamples)
    for (i in 0 until numSamples) {
        // Clip and convert to PCM 16-bit
        val s = max(-1.0, min(1.0, samples[i]))
        buffer[i] = (s * Short.MAX_VALUE).toInt().toShort()
    }

    try {
        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build())
            .setAudioFormat(AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build())
            .setBufferSizeInBytes(buffer.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        audioTrack.write(buffer, 0, buffer.size)
        audioTrack.play()
        
        // Release resources after playback
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            try {
                audioTrack.stop()
                audioTrack.release()
            } catch (_: Exception) {}
        }, (durationSeconds * 1000).toLong() + 500)
        
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
