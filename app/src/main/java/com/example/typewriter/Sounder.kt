package com.example.typewriter

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import java.util.Random
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** Typewriter sounds generated in code, no audio files needed. */
class Sounder {
    var enabled = true

    private val rate = 22050
    private val rnd = Random(7)
    private val handler = Handler(Looper.getMainLooper())

    private val clicks = List(3) { i -> track(clickPcm(pitch = 1f + i * 0.09f, vol = 0.9f)) }
    private var next = 0
    private val thunk = track(clickPcm(pitch = 0.65f, vol = 1.0f))
    private val soft = track(clickPcm(pitch = 1.3f, vol = 0.45f))
    private val slide = track(slidePcm())
    private val bell = track(bellPcm())

    fun click() = play(clicks[next++ % clicks.size])
    fun space() = play(thunk)
    fun soft() = play(soft)
    fun enter() {
        play(slide)
        handler.postDelayed({ play(bell) }, 190)
    }

    fun release() {
        handler.removeCallbacksAndMessages(null)
        (clicks + listOf(thunk, soft, slide, bell)).forEach {
            try { it.release() } catch (_: Exception) {}
        }
    }

    private fun play(t: AudioTrack) {
        if (!enabled) return
        try {
            t.stop()
            t.reloadStaticData()
            t.play()
        } catch (_: Exception) {
        }
    }

    private fun track(pcm: ShortArray): AudioTrack {
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        t.write(pcm, 0, pcm.size)
        return t
    }

    private fun toShort(x: Float): Short = (x.coerceIn(-1f, 1f) * 32767f).toInt().toShort()

    private fun clickPcm(pitch: Float, vol: Float): ShortArray {
        val n = (rate * 0.07f).toInt()
        val out = ShortArray(n)
        var prev = 0f
        var phase = 0.0
        for (i in 0 until n) {
            val t = i / rate.toFloat()
            val noise = rnd.nextFloat() * 2f - 1f
            val hp = noise - prev
            prev = noise
            val freq = (55f + 120f * exp(-t / 0.02f)) * pitch
            phase += 2.0 * PI * freq / rate
            val thump = sin(phase).toFloat() * exp(-t / 0.025f) * 0.7f
            val tick = hp * exp(-t / 0.006f) * 0.5f
            out[i] = toShort((thump + tick) * vol)
        }
        return out
    }

    private fun slidePcm(): ShortArray {
        val n = (rate * 0.25f).toInt()
        val out = ShortArray(n)
        var prev = 0f
        for (i in 0 until n) {
            val t = i / n.toFloat()
            val noise = rnd.nextFloat() * 2f - 1f
            val hp = noise - prev
            prev = noise
            out[i] = toShort(hp * (1f - t) * 0.18f)
        }
        return out
    }

    private fun bellPcm(): ShortArray {
        val n = (rate * 0.9f).toInt()
        val out = ShortArray(n)
        val freqs = floatArrayOf(2093f, 3136f, 4186f)
        for (i in 0 until n) {
            val t = i / rate.toFloat()
            val attack = if (t < 0.003f) t / 0.003f else 1f
            var s = 0f
            for (k in freqs.indices) {
                s += sin(2.0 * PI * freqs[k] * t).toFloat() / (k + 1)
            }
            out[i] = toShort(s * exp(-t / 0.22f) * attack * 0.22f)
        }
        return out
    }
}
