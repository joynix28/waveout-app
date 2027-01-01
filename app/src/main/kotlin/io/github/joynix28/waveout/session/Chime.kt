// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.session

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** Deux notes douces, comme deux gouttes, quand la séance est finie. */
object Chime {
    fun play(@Suppress("UNUSED_PARAMETER") ctx: Context) {
        thread {
            runCatching {
                val rate = 44100; val n = rate * 9 / 10; val x = ShortArray(n)
                for ((hz, at) in listOf(880.0 to 0.0, 1318.5 to 0.16)) for (i in (at * rate).toInt() until n) { val t = i / rate.toDouble() - at; x[i] = (x[i] + sin(2 * PI * hz * t * (1 + 0.04 * exp(-t * 40))) * exp(-t * 6) * minOf(1.0, t * 300) * 6500).toInt().toShort() }
                val track = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()).setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(n * 2).build()
                track.write(x, 0, n); track.play(); Thread.sleep(1000); track.release()
            }
        }
    }
}
