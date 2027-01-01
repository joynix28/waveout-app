// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.data

import io.github.joynix28.waveout.sound.Buzz
import io.github.joynix28.waveout.sound.Kind
import io.github.joynix28.waveout.sound.Part
import io.github.joynix28.waveout.sound.Program
import io.github.joynix28.waveout.sound.Step

enum class Shape { STEADY, PULSE, SWEEP }

/** Le son que l'on compose soi-même. */
object Lab {
    const val ID = "lab"
    fun step(s: Settings): Step {
        val hz = s.labHz.value.toDouble(); val shape = s.labShape.value
        return Step(Part.TONE, 30.0, hz, if (shape == Shape.SWEEP) s.labTo.value.toDouble() else hz, if (shape == Shape.SWEEP) s.labPeriod.value.toDouble() else 0.0, if (shape == Shape.PULSE) s.labPulse.value.toDouble() else 0.0, s.labDuty.value.toDouble(), s.labWave.value)
    }
    fun program(s: Settings, id: String = ID, title: String? = null, seconds: Int = 60) = Program(id, Kind.OWN, listOf(step(s)), seconds, s.target.value, Buzz.STRONG, title)
}
