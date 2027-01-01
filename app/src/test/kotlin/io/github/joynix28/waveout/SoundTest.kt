// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout

import io.github.joynix28.waveout.sound.*
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundTest {
    private val rate = 48000
    private fun render(p: Program, s: Double, drive: Double = 0.0): FloatArray { val x = FloatArray((s * rate).toInt()); Synth(p, rate, s).fill(x, x.size, drive); return x }
    private fun tone(vararg s: Step) = Program("t", Kind.OWN, s.toList(), 10)

    @Test fun `la note demandée est celle qui sort`() {
        for (hz in listOf(165.0, 440.0, 3000.0)) { val x = render(tone(Step(Part.TONE, 2.0, hz)), 1.0); var n = 0; for (i in 1 until x.size) if (x[i - 1] <= 0 && x[i] > 0) n++; assertEquals(hz, n.toDouble(), 2.0) }
    }

    @Test fun `aucun programme ne dépasse, ne claque ni ne se tait`() {
        for (p in Programs.all) {
            val s = 30.0; val x = render(p, s); assertTrue(p.id, x.all { abs(it) <= 1f })
            if (p.silent) { assertTrue(x.all { it == 0f }); continue }
            assertTrue(p.id, x.any { abs(it) > 0.3f })
            // Un claquement est un saut plus grand que ce que la plus haute note peut faire d'un échantillon à l'autre.
            if (p.steps.all { it.wave == Wave.SINE }) { val most = 2 * sin(PI * p.high / rate) + 0.02; for (i in 1 until x.size) assertTrue("${p.id} à ${i / rate.toFloat()} s", abs(x[i] - x[i - 1]) <= most) }
        }
    }

    @Test fun `une durée courte passe tout le programme`() { val s = Synth(Programs.deep, rate, 12.0); val seen = HashSet<Int>(); val b = FloatArray(480); repeat(1199) { s.fill(b, 480); seen += s.stepIndex }; assertEquals(Programs.deep.steps.indices.toSet(), seen) }

    @Test fun `l'amplification remplit sans dépasser`() { fun force(x: FloatArray): Double { return x.map { it * it }.average() }
        val p = tone(Step(Part.TONE, 2.0, 200.0)); val b = render(p, 1.0, 1.0); assertTrue(b.all { abs(it) <= 1f }); assertTrue(force(b) > force(render(p, 1.0)) * 1.4) }

    @Test fun `la puissance va du silence au plein`() { assertEquals(0f, Player.gain(0f)); assertEquals(1f, Player.gain(1f), 1e-6f); var last = 0f; for (i in 1..100) { val g = Player.gain(i / 100f); assertTrue(g > last); last = g } }

    @Test fun `les gouttes ont la bonne note`() { assertEquals(165.0, Droplet.hz(0.81), 3.0); assertEquals(0.5, Droplet.radiusMm(Droplet.hz(0.5)), 1e-6); assertEquals(43.0, Droplet.hz(2.0), 1.0) }

    @Test fun `le fichier WAV est juste`() { for (pcm in Pcm.entries) { val o = ByteArrayOutputStream(); Wav.write(o, Programs.water, 2, 44100, pcm, 0.9f); assertEquals(44 + 2 * 44100 * 2 * pcm.bytes, o.size()); assertEquals("RIFF", String(o.toByteArray(), 0, 4)) } }

    @Test fun `le micro reconnaît une note et ignore les autres`() { val n = 5760; val x = ShortArray(n) { (sin(2 * PI * 1000 * it / 48000) * 16384).toInt().toShort() }; val at = Ear.level(x, 0, n, 1000.0); assertEquals(-6f, at, 1f); assertTrue(at - Ear.level(x, 0, n, 2000.0) > 40) }
}
