// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.sound

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Le moteur de vibration, qui aide les gouttes à se détacher. */
class Motor(ctx: Context) {
    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= 31) ctx.getSystemService(VibratorManager::class.java).defaultVibrator else @Suppress("DEPRECATION") (ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator)
    val present: Boolean get() = vibrator.hasVibrator()

    fun start(buzz: Buzz) {
        if (!present) return
        val effect = when (buzz) {
            Buzz.OFF -> { stop(); return }
            Buzz.SOFT -> waves(longArrayOf(0, 300, 500), 90)
            Buzz.STRONG -> waves(longArrayOf(0, 900, 100), 255)
            Buzz.RHYTHM -> waves(longArrayOf(0, 90, 60, 90, 60, 240, 160), 255)
        }
        if (Build.VERSION.SDK_INT >= 33) vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA))
        else @Suppress("DEPRECATION") vibrator.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
    }

    private fun waves(times: LongArray, force: Int): VibrationEffect =
        if (vibrator.hasAmplitudeControl()) VibrationEffect.createWaveform(times, IntArray(times.size) { if (it % 2 == 1) force else 0 }, 0) else VibrationEffect.createWaveform(times, 0)

    fun stop() = vibrator.cancel()
}
