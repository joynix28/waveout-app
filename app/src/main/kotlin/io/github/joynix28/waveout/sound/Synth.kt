// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.sound

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tan
import kotlin.math.tanh

/**
 * Fabrique les échantillons d'un programme, sans rien d'Android : les essais le lisent tel quel.
 *
 * La phase avance d'un échantillon au suivant et ne saute jamais, et chaque changement de niveau est adouci :
 * ni un changement de fréquence ni une coupure ne claquent.
 *
 * @param seconds durée voulue ; 0 : sans fin. Plus courte que le programme, celui-ci est accéléré pour passer en entier.
 */
class Synth(program: Program, val rate: Int, seconds: Double) {
    private val steps: List<Step>
    init {
        val k = if (seconds > 0 && seconds < program.cycle) seconds / program.cycle else 1.0
        steps = if (k == 1.0) program.steps else program.steps.map { it.copy(seconds = it.seconds * k, period = it.period * k) }
    }
    private val nyquist = rate * 0.45
    private val soft = 1 - exp(-1.0 / (rate * 0.003))
    private val glide = 1 - exp(-1.0 / (rate * 0.02))

    private var index = 0
    private var inStep = 0L
    private var phase = 0.0
    private var amp = 0.0
    private var liveHz = 0.0
    private var liveClock = 0L
    private var seed = 0x2F6E2B1
    private var low = 0.0
    private var band = 0.0

    /** Un réglage en direct (le labo) : remplace les étapes tant qu'il est là, et glisse vers chaque nouvelle fréquence. */
    @Volatile var live: Step? = null

    var hz = 0.0; private set
    val part: Part get() = (live ?: steps[index]).part
    val stepIndex: Int get() = index

    /** Remplit [out] avec [n] échantillons entre -1 et 1. @param drive 0 : tel quel ; 1 : aussi plein que possible. */
    fun fill(out: FloatArray, n: Int, drive: Double = 0.0) {
        val push = 1 + drive.coerceIn(0.0, 1.0) * 3
        val norm = tanh(push)
        for (i in 0 until n) {
            val now = live
            val step: Step; val t: Double
            if (now != null) { step = now; t = liveClock++ / rate.toDouble() } else {
                if (inStep >= steps[index].seconds * rate) { index = (index + 1) % steps.size; inStep = 0 }
                step = steps[index]; t = inStep++ / rate.toDouble()
            }
            var f = step.hzAt(t).coerceIn(1.0, nyquist)
            if (now != null) { if (liveHz == 0.0) liveHz = f; liveHz += (f - liveHz) * glide; f = liveHz }
            hz = f
            val dt = f / rate
            phase += dt; if (phase >= 1) phase -= 1
            val open = step.pulse <= 0 || (t * step.pulse) % 1.0 < step.duty
            amp += ((if (open) step.level else 0.0) - amp) * soft
            var v = wave(step.wave, phase, dt, f)
            if (drive > 0) v = tanh(v * push) / norm
            out[i] = (v * amp).toFloat()
        }
    }

    private fun wave(w: Wave, p: Double, dt: Double, f: Double): Double = when (w) {
        Wave.SINE -> sin(2 * PI * p)
        Wave.TRIANGLE -> 1 - 4 * abs(((p + 0.25) % 1.0) - 0.5)
        Wave.SQUARE -> ((if (p < 0.5) 1.0 else -1.0) + edge(p, dt) - edge((p + 0.5) % 1.0, dt)).coerceIn(-1.0, 1.0)
        Wave.SAW -> (2 * p - 1 - edge(p, dt)).coerceIn(-1.0, 1.0)
        Wave.NOISE -> noise(f)
    }

    /** Arrondit les angles du carré et de la dent de scie : sans cela ils ajoutent de fausses notes (repliement). */
    private fun edge(p: Double, dt: Double): Double = when {
        p < dt -> { val x = p / dt; x + x - x * x - 1 }
        p > 1 - dt -> { val x = (p - 1) / dt; x * x + x + x + 1 }
        else -> 0.0
    }

    /** Un souffle centré sur [f] : bruit blanc dans un filtre passe-bande. */
    private fun noise(f: Double): Double {
        seed = seed xor (seed shl 13); seed = seed xor (seed ushr 17); seed = seed xor (seed shl 5)
        val white = seed / 2147483648.0
        val g = tan(PI * (f / rate).coerceAtMost(0.45)); val k = 0.8
        val a = 1 / (1 + g * (g + k))
        val v1 = a * (band + g * (white - low)); val v2 = low + g * v1
        band = 2 * v1 - band; low = 2 * v2 - low
        return (v1 * 2.2).coerceIn(-1.0, 1.0)
    }
}
