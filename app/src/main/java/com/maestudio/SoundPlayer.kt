package com.maestudio

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlin.math.*

class SoundPlayer {

    fun playClick()    = Thread { playClickSync() }.start()
    fun playWork()     = Thread { playToneSync(440f,  1000) }.start()
    fun playRest()     = Thread {
        playToneSync(659f, 600); Thread.sleep(60)
        playToneSync(392f, 600)
    }.start()
    fun playComplete() = Thread {
        playToneSync(440f, 400); Thread.sleep(60)
        playToneSync(523f, 400); Thread.sleep(60)
        playToneSync(659f, 600)
    }.start()

    private fun playClickSync() {
        val rate = 44100
        val ms   = 200
        val n    = rate * ms / 1000
        val buf  = ShortArray(n)
        val attackSamples = (rate * 0.002).toInt()
        for (i in buf.indices) {
            val env  = (if (i < attackSamples) i.toDouble() / attackSamples else 1.0) * exp(-30.0 * i / n)
            buf[i]   = (loud(env * sin(2.0 * PI * 400.0 * i / rate)) * 0.98 * Short.MAX_VALUE).toInt().toShort()
        }
        playBuf(buf, rate, ms)
    }

    private fun playToneSync(freq: Float, ms: Int) {
        val rate = 44100
        val n    = rate * ms / 1000
        val buf  = ShortArray(n)
        val attack = (rate * 0.008).toInt()
        for (i in buf.indices) {
            val env = (if (i < attack) i.toDouble() / attack else 1.0) * exp(-4.5 * i / n)
            buf[i]  = (loud(env * sin(2.0 * PI * freq * i / rate)) * 0.95 * Short.MAX_VALUE).toInt().toShort()
        }
        playBuf(buf, rate, ms)
    }

    // El parlante del Galaxy S II casi no reproduce 400-660 Hz: saturando casi hasta onda
    // cuadrada el tono queda al maximo digital y gana armonicos agudos que ese parlante
    // si reproduce. La nota es la misma; el timbre queda mas de alarma.
    private fun loud(x: Double) = tanh(TONE_GAIN * x) / tanh(TONE_GAIN)

    private fun playBuf(buf: ShortArray, rate: Int, ms: Int) {
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            @Suppress("DEPRECATION")
            val track = AudioTrack(
                AudioManager.STREAM_MUSIC, rate,
                AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
                maxOf(buf.size * 2, minBuf), AudioTrack.MODE_STATIC
            )
            track.write(buf, 0, buf.size)
            track.play()
            Thread.sleep(ms.toLong() + 40)
            track.stop()
            track.release()
        } catch (_: Exception) {}
    }

    private companion object {
        const val TONE_GAIN = 50.0
    }
}
