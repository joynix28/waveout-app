// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.sound

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin

/**
 * Mesure un haut-parleur avec le micro du téléphone : douze notes, et pour chacune la force entendue.
 * Rien n'est enregistré : chaque note devient un seul nombre, et le son est oublié.
 */
class Ear(private val ctx: Context) {
    companion object {
        val notes = listOf(200.0, 315.0, 500.0, 800.0, 1000.0, 1250.0, 1600.0, 2000.0, 2500.0, 3150.0, 4000.0, 6300.0)
        private const val RATE = 48000
        private const val NOTE = 0.24
        private const val GAP = 0.08

        /** La force d'une seule note dans un morceau de son (Goertzel), en décibels. */
        fun level(x: ShortArray, from: Int, n: Int, hz: Double): Float {
            val w = 2 * PI * hz / RATE; val c = 2 * cos(w); var a = 0.0; var b = 0.0
            for (i in 0 until n) { val win = 0.5 - 0.5 * cos(2 * PI * i / n); val s = x[from + i] / 32768.0 * win + c * a - b; b = a; a = s }
            val p = (a * a + b * b - c * a * b) / (n.toDouble() * n / 16)
            return (10 * log10(p + 1e-12)).toFloat()
        }
    }

    class Result(val levels: List<Float>, val noise: List<Float>) {
        /** Trop de bruit autour, ou un micro bouché : la mesure ne veut rien dire. */
        val clear: Boolean get() = levels.zip(noise).count { (l, n) -> l - n > 8 } >= 6
    }

    /** Bloquant, environ cinq secondes. L'autorisation du micro doit être donnée. @return rien si le micro ou le son a refusé */
    @SuppressLint("MissingPermission")
    fun measure(target: Target, swapped: Boolean, power: Float): Result? {
        val manager = ctx.getSystemService(AudioManager::class.java)
        val raw = manager.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED) == "true"
        val min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val rec = runCatching { AudioRecord(if (raw) MediaRecorder.AudioSource.UNPROCESSED else MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, RATE)) }.getOrNull() ?: return null
        if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); return null }
        val lead = 0.7; val all = ((lead + notes.size * (NOTE + GAP) + 1.0) * RATE).toInt()
        val heard = ShortArray(all); var got = 0
        val sink = runCatching { Sink(ctx, target, RATE, Pcm.INT16) }.getOrNull() ?: run { rec.release(); return null }
        try {
            rec.startRecording()
            val ear = thread { while (got < all) { val r = rec.read(heard, got, minOf(2048, all - got)); if (r <= 0) break; got += r } }
            if (sink.routed().any { Outputs.worn(it) }) return null
            val n = RATE / 50; val out = FloatArray(n * 2); val gain = Player.gain(power)
            val top = if (target == Target.BOTTOM) 0f else gain; val bottom = if (target == Target.TOP) 0f else gain
            val l = if (swapped) bottom else top; val r = if (swapped) top else bottom
            var phase = 0.0
            for (block in 0 until ((lead + notes.size * (NOTE + GAP)) * 50).toInt()) {
                for (i in 0 until n) {
                    val t = (block * n + i) / RATE.toDouble() - lead
                    val k = (t / (NOTE + GAP)).toInt(); val x = t - k * (NOTE + GAP)
                    var v = 0.0
                    if (t >= 0 && k < notes.size && x < NOTE) { phase = (phase + notes[k] / RATE) % 1.0; v = sin(2 * PI * phase) * minOf(1.0, x / 0.01, (NOTE - x) / 0.01) }
                    out[2 * i] = (v * l).toFloat(); out[2 * i + 1] = (v * r).toFloat()
                }
                if (!sink.write(out, n)) return null
            }
            ear.join(4000)
        } finally { runCatching { rec.stop() }; rec.release(); sink.close() }
        if (got < all / 2) return null
        // Le son met un moment à sortir, différent sur chaque téléphone : on garde, pour chaque note, son meilleur passage autour de l'heure prévue.
        val w = (0.12 * RATE).toInt(); val quiet = (0.3 * RATE).toInt()
        val levels = notes.mapIndexed { k, hz ->
            val at = ((lead + k * (NOTE + GAP)) * RATE).toInt()
            (0..30).maxOf { d -> val from = at - RATE / 20 + d * RATE / 50; if (from < 0 || from + w > got) -120f else level(heard, from, w, hz) }
        }
        return Result(levels, notes.map { level(heard, quiet, w, it) })
    }
}
