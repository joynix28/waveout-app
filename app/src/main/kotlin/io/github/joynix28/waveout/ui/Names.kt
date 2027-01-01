// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.ui

import android.content.Context
import android.media.AudioDeviceInfo
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.joynix28.waveout.R
import io.github.joynix28.waveout.data.Lab
import io.github.joynix28.waveout.data.Shape
import io.github.joynix28.waveout.sound.Buzz
import io.github.joynix28.waveout.sound.Kind
import io.github.joynix28.waveout.sound.Part
import io.github.joynix28.waveout.sound.Program
import io.github.joynix28.waveout.sound.Target
import io.github.joynix28.waveout.sound.Wave
import java.util.Locale
import kotlin.math.roundToInt

private class Face(val name: Int, val about: Int, val icon: Int)
private val faces = mapOf(
    "water" to Face(R.string.p_water, R.string.pd_water, R.drawable.ic_drop), "splash" to Face(R.string.p_splash, R.string.pd_splash, R.drawable.ic_bolt),
    "classic" to Face(R.string.p_classic, R.string.pd_classic, R.drawable.ic_waves), "deep" to Face(R.string.p_deep, R.string.pd_deep, R.drawable.ic_hourglass),
    "mist" to Face(R.string.p_mist, R.string.pd_mist, R.drawable.ic_dust), "earpiece" to Face(R.string.p_earpiece, R.string.pd_earpiece, R.drawable.ic_earpiece),
    "mic" to Face(R.string.p_mic, R.string.pd_mic, R.drawable.ic_mic), "dust" to Face(R.string.p_dust, R.string.pd_dust, R.drawable.ic_dust),
    "fine" to Face(R.string.p_fine, R.string.pd_fine, R.drawable.ic_heartbeat), "mesh" to Face(R.string.p_mesh, R.string.pd_mesh, R.drawable.ic_mesh),
    "full" to Face(R.string.p_full, R.string.pd_full, R.drawable.ic_star), "everything" to Face(R.string.p_everything, R.string.pd_everything, R.drawable.ic_volume_up),
    "sweep" to Face(R.string.p_sweep, R.string.pd_sweep, R.drawable.ic_repeat), "gentle" to Face(R.string.p_gentle, R.string.pd_gentle, R.drawable.ic_shield),
    "dry" to Face(R.string.p_dry, R.string.pd_dry, R.drawable.ic_schedule), "motor" to Face(R.string.p_motor, R.string.pd_motor, R.drawable.ic_vibration),
    Lab.ID to Face(R.string.tab_lab, R.string.pd_own, R.drawable.ic_tune),
)

fun Program.title(c: Context): String = title ?: faces[id]?.let { c.getString(it.name) } ?: c.getString(R.string.app_name)
@Composable fun Program.name(): String = title ?: stringResource(faces[id]?.name ?: R.string.app_name)
val Program.about: Int get() = faces[id]?.about ?: R.string.pd_own
val Program.icon: Int get() = faces[id]?.icon ?: R.drawable.ic_tune

val Kind.label: Int get() = when (this) { Kind.WATER -> R.string.k_water; Kind.DUST -> R.string.k_dust; Kind.FULL -> R.string.k_full; Kind.CARE -> R.string.k_care; Kind.OWN -> R.string.k_own }
val Part.label: Int get() = when (this) { Part.PUSH -> R.string.part_push; Part.LOOSEN -> R.string.part_loosen; Part.SHAKE -> R.string.part_shake; Part.FINISH -> R.string.part_finish; Part.TONE -> R.string.part_tone; Part.REST -> R.string.part_rest }
val Buzz.label: Int get() = when (this) { Buzz.OFF -> R.string.buzz_off; Buzz.SOFT -> R.string.buzz_soft; Buzz.STRONG -> R.string.buzz_strong; Buzz.RHYTHM -> R.string.buzz_rhythm }
val Wave.label: Int get() = when (this) { Wave.SINE -> R.string.wave_sine; Wave.TRIANGLE -> R.string.wave_triangle; Wave.SQUARE -> R.string.wave_square; Wave.SAW -> R.string.wave_saw; Wave.NOISE -> R.string.wave_noise }
val Shape.label: Int get() = when (this) { Shape.STEADY -> R.string.shape_steady; Shape.PULSE -> R.string.shape_pulse; Shape.SWEEP -> R.string.shape_sweep }
val Target.label: Int get() = when (this) { Target.ALL -> R.string.target_all; Target.BOTTOM -> R.string.target_bottom; Target.TOP -> R.string.target_top; Target.EARPIECE -> R.string.target_earpiece; Target.ALTERNATE -> R.string.target_alternate; Target.EVERYWHERE -> R.string.target_everywhere }
val Target.icon: Int get() = when (this) { Target.ALL -> R.drawable.ic_volume_up; Target.BOTTOM -> R.drawable.ic_down; Target.TOP -> R.drawable.ic_up; Target.EARPIECE -> R.drawable.ic_earpiece; Target.ALTERNATE -> R.drawable.ic_shuffle; Target.EVERYWHERE -> R.drawable.ic_bolt }

fun outputName(type: Int): Int = when (type) { AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, 24 -> R.string.out_speaker; AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> R.string.out_earpiece; else -> R.string.out_other }

/** 75 → « 1:15 » */
fun clockText(s: Float): String { val n = s.coerceAtLeast(0f).let { kotlin.math.ceil(it - 0.05f).toInt().coerceAtLeast(0) }; return if (n >= 3600) String.format(Locale.ROOT, "%d:%02d:%02d", n / 3600, n / 60 % 60, n % 60) else String.format(Locale.ROOT, "%d:%02d", n / 60, n % 60) }
fun hzText(hz: Float): String = if (hz >= 10000) String.format(Locale.getDefault(), "%.1f kHz", hz / 1000) else if (hz >= 1000) String.format(Locale.getDefault(), "%.2f kHz", hz / 1000) else "${hz.roundToInt()} Hz"
fun percent(v: Float) = "${(v * 100).roundToInt()} %"
