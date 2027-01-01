// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.sound

import kotlin.math.PI
import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.sqrt

enum class Wave { SINE, TRIANGLE, SQUARE, SAW, NOISE }

/** D'où le son doit sortir. BOTTOM et TOP sont les deux voies stéréo ; EARPIECE, le haut-parleur d'appel. */
enum class Target { ALL, BOTTOM, TOP, EARPIECE, ALTERNATE, EVERYWHERE }

enum class Pcm { INT16, INT24, FLOAT }

enum class Buzz { OFF, SOFT, STRONG, RHYTHM }

/** Ce que fait une étape, pour la nommer à l'écran. */
enum class Part { PUSH, LOOSEN, SHAKE, FINISH, TONE, REST }

enum class Kind { WATER, DUST, FULL, CARE, OWN }

/**
 * Une étape d'un programme.
 * @param period durée d'un aller-retour du balayage, en secondes ; 0 : un seul glissement de [from] à [to]
 * @param pulse  coupures par seconde ; 0 : son continu
 * @param duty   part du temps où le son passe, quand il est coupé
 */
data class Step(
    val part: Part, val seconds: Double, val from: Double, val to: Double = from, val period: Double = 0.0,
    val pulse: Double = 0.0, val duty: Double = 0.6, val wave: Wave = Wave.SINE, val level: Double = 1.0,
) {
    fun hzAt(t: Double): Double {
        if (from == to) return from
        val x = if (period > 0) { val p = (t / period) % 1.0; if (p < 0.5) p * 2 else 2 - p * 2 } else (t / seconds).coerceIn(0.0, 1.0)
        // En octaves : l'oreille et la membrane passent autant de temps dans les graves que dans les aigus.
        return from * (to / from).pow(x)
    }
}

data class Program(
    val id: String, val kind: Kind, val steps: List<Step>, val seconds: Int,
    val target: Target = Target.ALL, val buzz: Buzz = Buzz.STRONG, val title: String? = null,
) {
    /** Les étapes se répètent jusqu'à la fin du temps choisi. */
    val cycle: Double get() = steps.sumOf { it.seconds }
    val low: Double get() = steps.filter { it.level > 0 }.minOfOrNull { minOf(it.from, it.to) } ?: 0.0
    val high: Double get() = steps.filter { it.level > 0 }.maxOfOrNull { maxOf(it.from, it.to) } ?: 0.0
    val silent: Boolean get() = steps.all { it.level == 0.0 }
}

/**
 * Les programmes livrés. Trois idées les guident (voir docs/science.md) :
 *  - vers 165 Hz la membrane fait de grands mouvements lents, et des coupures la font pousser par à-coups ;
 *  - une goutte vibre d'elle-même à une fréquence qui dépend de sa taille (voir [Droplet]) : on balaie donc, puisqu'elles sont de toutes les tailles ;
 *  - un petit haut-parleur a sa propre résonance, entre 500 et 2 000 Hz : c'est là qu'il remue le plus d'air.
 */
object Programs {
    private fun push(s: Double, hz: Double = 165.0, pulse: Double = 3.5, level: Double = 1.0) = Step(Part.PUSH, s, hz, pulse = pulse, level = level)
    private fun rest(s: Double) = Step(Part.REST, s, 165.0, level = 0.0)

    val water = Program("water", Kind.WATER, listOf(push(8.0), Step(Part.LOOSEN, 8.0, 120.0, 420.0, 4.0), Step(Part.FINISH, 6.0, 420.0, 1100.0, 3.0), push(6.0, 180.0, 6.0), rest(2.0)), 60)
    val splash = Program("splash", Kind.WATER, listOf(push(5.0), Step(Part.LOOSEN, 7.0, 130.0, 700.0, 3.5), push(3.0, 165.0, 8.0)), 15)
    val classic = Program("classic", Kind.WATER, listOf(Step(Part.PUSH, 30.0, 165.0)), 30)
    val deep = Program("deep", Kind.WATER, listOf(push(15.0, 150.0, 2.5), Step(Part.LOOSEN, 20.0, 80.0, 350.0, 5.0), Step(Part.FINISH, 15.0, 350.0, 1500.0, 5.0), push(6.0, 165.0, 8.0), rest(4.0)), 180)
    val mist = Program("mist", Kind.WATER, listOf(Step(Part.LOOSEN, 14.0, 300.0, 1200.0, 3.5), Step(Part.SHAKE, 8.0, 800.0, pulse = 10.0, duty = 0.5), Step(Part.FINISH, 8.0, 1200.0, 2200.0, 4.0)), 45)
    val earpiece = Program("earpiece", Kind.WATER, listOf(Step(Part.LOOSEN, 12.0, 300.0, 1000.0, 4.0, level = 0.8), Step(Part.SHAKE, 8.0, 500.0, pulse = 6.0, level = 0.8), Step(Part.FINISH, 8.0, 1000.0, 2500.0, 4.0, level = 0.7), rest(2.0)), 40, Target.EARPIECE, Buzz.SOFT)
    val mic = Program("mic", Kind.WATER, listOf(Step(Part.SHAKE, 10.0, 200.0, pulse = 5.0), Step(Part.LOOSEN, 12.0, 200.0, 1000.0, 3.0), Step(Part.FINISH, 8.0, 800.0, 3000.0, 4.0)), 45, Target.BOTTOM)
    val dust = Program("dust", Kind.DUST, listOf(Step(Part.LOOSEN, 10.0, 200.0, 2000.0, 2.5), Step(Part.SHAKE, 6.0, 300.0, pulse = 9.0, duty = 0.45), Step(Part.FINISH, 8.0, 2000.0, 6000.0, 4.0, level = 0.8)), 45)
    val fine = Program("fine", Kind.DUST, listOf(Step(Part.LOOSEN, 12.0, 1000.0, 6000.0, 3.0, level = 0.8), Step(Part.SHAKE, 8.0, 3000.0, wave = Wave.NOISE, pulse = 6.0, level = 0.8)), 40)
    val mesh = Program("mesh", Kind.DUST, listOf(Step(Part.SHAKE, 8.0, 180.0, pulse = 8.0, duty = 0.35, wave = Wave.SQUARE, level = 0.8), Step(Part.LOOSEN, 8.0, 300.0, 1500.0, 2.0), Step(Part.SHAKE, 6.0, 700.0, pulse = 12.0, duty = 0.4)), 45)
    val full = Program("full", Kind.FULL, listOf(push(12.0), Step(Part.LOOSEN, 16.0, 100.0, 500.0, 4.0), Step(Part.SHAKE, 10.0, 250.0, pulse = 8.0, duty = 0.45), Step(Part.FINISH, 14.0, 500.0, 4000.0, 4.0), rest(3.0)), 120)
    val everything = Program("everything", Kind.FULL, listOf(push(10.0), Step(Part.LOOSEN, 12.0, 150.0, 900.0, 3.0), Step(Part.SHAKE, 8.0, 400.0, pulse = 10.0, duty = 0.45), Step(Part.FINISH, 10.0, 900.0, 3000.0, 4.0)), 90, Target.EVERYWHERE)
    val sweep = Program("sweep", Kind.FULL, listOf(Step(Part.LOOSEN, 30.0, 80.0, 12000.0, 15.0, level = 0.8)), 60)
    val gentle = Program("gentle", Kind.CARE, listOf(push(10.0, 165.0, 2.0, 0.45), Step(Part.LOOSEN, 14.0, 150.0, 600.0, 7.0, level = 0.45), rest(2.0)), 60, buzz = Buzz.OFF)
    val dry = Program("dry", Kind.CARE, listOf(Step(Part.LOOSEN, 20.0, 150.0, 800.0, 5.0, level = 0.7), rest(25.0)), 600, buzz = Buzz.OFF)
    val motor = Program("motor", Kind.CARE, listOf(rest(30.0)), 30)

    val all = listOf(water, splash, classic, deep, mist, earpiece, mic, dust, fine, mesh, full, everything, sweep, gentle, dry, motor)
}

/**
 * La fréquence propre d'une goutte d'eau libre, mode d'ovalisation (Rayleigh, 1879) : f = (1/2π)·√(8σ / ρR³).
 * Posée sur une grille, elle s'en écarte un peu : c'est un ordre de grandeur, pas un réglage au hertz près.
 */
object Droplet {
    private const val SIGMA = 0.0728
    private const val RHO = 998.0
    fun hz(radiusMm: Double): Double { val r = radiusMm / 1000; return sqrt(8 * SIGMA / (RHO * r * r * r)) / (2 * PI) }
    fun radiusMm(hz: Double): Double { val w = 2 * PI * hz; return cbrt(8 * SIGMA / (RHO * w * w)) * 1000 }
}
