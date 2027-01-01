// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.sound

import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/** Écrit un programme dans un fichier WAV : les mêmes échantillons que ceux du haut-parleur. */
object Wav {
    fun write(out: OutputStream, program: Program, seconds: Int, rate: Int, pcm: Pcm, gain: Float) {
        val size = pcm.bytes; val frames = seconds.toLong() * rate; val bytes = (frames * size * 2).toInt()
        val head = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        head.put("RIFF".toByteArray()).putInt(36 + bytes).put("WAVEfmt ".toByteArray()).putInt(16)
        head.putShort(if (pcm == Pcm.FLOAT) 3 else 1).putShort(2).putInt(rate).putInt(rate * size * 2).putShort((size * 2).toShort()).putShort((size * 8).toShort())
        head.put("data".toByteArray()).putInt(bytes)
        out.write(head.array())
        val synth = Synth(program, rate, seconds.toDouble())
        val mono = FloatArray(4096); val stereo = FloatArray(8192); val raw = ByteBuffer.allocate(8192 * 4).order(ByteOrder.LITTLE_ENDIAN)
        var left = frames
        while (left > 0) {
            val n = minOf(left, mono.size.toLong()).toInt()
            synth.fill(mono, n)
            for (i in 0 until n) { val done = frames - left + i; val fade = minOf(1f, done / (rate * 0.05f), (frames - done) / (rate * 0.05f)); val v = mono[i] * gain * fade; stereo[2 * i] = v; stereo[2 * i + 1] = v }
            raw.clear(); pcm.pack(stereo, n * 2, raw); out.write(raw.array(), 0, raw.position())
            left -= n
        }
    }
}

val Pcm.bytes: Int get() = when (this) { Pcm.INT16 -> 2; Pcm.INT24 -> 3; Pcm.FLOAT -> 4 }

/** Range [n] échantillons dans [to], au format choisi, petit-boutiste. */
fun Pcm.pack(from: FloatArray, n: Int, to: ByteBuffer) {
    when (this) {
        Pcm.INT16 -> for (i in 0 until n) to.putShort((from[i].coerceIn(-1f, 1f) * 32767).roundToInt().toShort())
        Pcm.INT24 -> for (i in 0 until n) { val v = (from[i].coerceIn(-1f, 1f) * 8388607).roundToInt(); to.put(v.toByte()).put((v shr 8).toByte()).put((v shr 16).toByte()) }
        Pcm.FLOAT -> for (i in 0 until n) to.putFloat(from[i].coerceIn(-1f, 1f))
    }
}
