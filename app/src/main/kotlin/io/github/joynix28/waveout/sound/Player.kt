// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.sound

import android.content.Context
import android.os.Process
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

enum class End { DONE, STOPPED, HEADPHONES, FAILED }

/** Ce qui se règle pendant que le son joue. */
class Control {
    /** De 0 à 1. */
    @Volatile var power = 0.85f
    /** De 0 à 1 : remplit le signal et demande une amplification à Android. */
    @Volatile var boost = 0f
    @Volatile var target = Target.ALL
    @Volatile var swapped = false
    @Volatile var paused = false
    @Volatile var stop = false
    /** En secondes ; 0 : sans fin. */
    @Volatile var total = 60.0
    @Volatile var live: Step? = null
}

/** Joue un programme jusqu'au bout, dans le fil d'exécution qui l'appelle. */
class Player(private val ctx: Context, private val program: Program, private val control: Control, private val rate: Int, private val pcm: Pcm) {
    data class Tick(val elapsed: Double, val hz: Double, val part: Part, val outputs: List<Int>)

    companion object {
        /** Un pour cent reste audible de près ; en dessous de zéro, rien. L'oreille entend des rapports, d'où la courbe. */
        fun gain(power: Float): Float = if (power <= 0f) 0f else 10.0.pow((power.coerceAtMost(1f) - 1f) * 48 / 20.0).toFloat()
    }

    fun run(tick: (Tick) -> Unit): End {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        val synth = Synth(program, rate, control.total)
        val n = rate / 50
        val mono = FloatArray(n); val stereo = FloatArray(n * 2)
        var sink = try { Sink(ctx, control.target, rate, pcm) } catch (e: Exception) { return End.FAILED }
        val soft = (1 - exp(-1.0 / (rate * 0.012))).toFloat()
        var level = 0f; var left = 0f; var right = 0f; var frames = 0L; var written = 0L; var tail = 0
        var end = End.DONE
        try {
            while (true) {
                val goal = control.target
                // Passer du haut-parleur à l'écouteur demande une autre sortie ; d'une voie à l'autre, non.
                if (lane(goal) != lane(sink.target)) { sink.close(); sink = try { Sink(ctx, goal, rate, pcm) } catch (e: Exception) { return End.FAILED }; level = 0f; written = 0 }
                val seconds = frames / rate.toDouble()
                val over = control.stop || control.total > 0 && seconds >= control.total - 0.06
                val quiet = over || control.paused
                synth.live = control.live
                if (quiet && level < 0.0005f) mono.fill(0f) else synth.fill(mono, n, control.boost.toDouble())
                // Les premières 0,4 s montent doucement : de quoi vérifier où va le son avant qu'il ne soit fort.
                val rise = minOf(1f, written / (rate * 0.4f))
                val want = if (quiet) 0f else gain(control.power) * rise
                val (wantL, wantR) = sides(goal, control.swapped, seconds)
                for (i in 0 until n) {
                    level += (want - level) * soft; left += (wantL - left) * soft; right += (wantR - right) * soft
                    val v = mono[i] * level
                    stereo[2 * i] = v * left; stereo[2 * i + 1] = v * right
                }
                sink.boost((control.boost * 900).toInt())
                if (!sink.write(stereo, n)) return End.FAILED
                written += n
                if (!control.paused && !over) frames += n
                val routed = sink.routed()
                if (routed.any { Outputs.worn(it) }) { end = End.HEADPHONES; break }
                tick(Tick(frames / rate.toDouble(), if (control.paused) 0.0 else synth.hz, synth.part, routed.map { it.type }))
                if (over && ++tail >= 5) { end = if (control.stop) End.STOPPED else End.DONE; break }
            }
        } finally { sink.close() }
        return end
    }

    private fun lane(t: Target) = when (t) { Target.EARPIECE -> 1; Target.EVERYWHERE -> 2; else -> 0 }

    /** Téléphone debout, la voie de droite sort presque toujours en bas ; [swapped] sert aux autres. */
    private fun sides(t: Target, swapped: Boolean, s: Double): Pair<Float, Float> {
        val (top, bottom) = when (t) {
            Target.TOP -> 1f to 0f
            Target.BOTTOM -> 0f to 1f
            Target.ALTERNATE -> { val x = (0.5 - 0.5 * cos(PI * s / 1.5)).coerceIn(0.0, 1.0); cos(x * PI / 2).toFloat() to sin(x * PI / 2).toFloat() }
            else -> 1f to 1f
        }
        return if (swapped) bottom to top else top to bottom
    }
}
