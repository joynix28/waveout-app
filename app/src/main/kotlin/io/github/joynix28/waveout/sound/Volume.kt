// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.sound

import android.content.Context
import android.media.AudioManager
import kotlin.math.roundToInt

/** Monte le volume du téléphone le temps d'une séance, puis le remet, même si l'application a été fermée de force. */
class Volume(ctx: Context) {
    private val manager = ctx.getSystemService(AudioManager::class.java)
    private val kept = ctx.getSharedPreferences("restore", Context.MODE_PRIVATE)

    fun raise(target: Target, percent: Int) {
        restore()
        val stream = if (target == Target.EARPIECE) AudioManager.STREAM_VOICE_CALL else AudioManager.STREAM_MUSIC
        val before = manager.getStreamVolume(stream)
        val goal = (manager.getStreamMaxVolume(stream) * percent / 100f).roundToInt().coerceAtLeast(1)
        if (goal == before) return
        kept.edit().putInt("stream", stream).putInt("before", before).putInt("set", goal).commit()
        // Refusé quand « Ne pas déranger » coupe tout : on joue alors au volume du moment.
        runCatching { manager.setStreamVolume(stream, goal, 0) }
    }

    fun restore() {
        val stream = kept.getInt("stream", -1); if (stream < 0) return
        // Touché entre-temps avec les boutons du téléphone : c'est ce choix-là qui reste.
        if (manager.getStreamVolume(stream) == kept.getInt("set", -1)) runCatching { manager.setStreamVolume(stream, kept.getInt("before", 0), 0) }
        kept.edit().remove("stream").remove("before").remove("set").commit()
    }
}
