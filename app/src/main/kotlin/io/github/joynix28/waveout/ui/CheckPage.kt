// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.joynix28.waveout.R
import io.github.joynix28.waveout.app
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.content.ContextCompat
import io.github.joynix28.waveout.session.Phase
import io.github.joynix28.waveout.session.Session
import io.github.joynix28.waveout.sound.Buzz
import io.github.joynix28.waveout.sound.Ear
import io.github.joynix28.waveout.sound.Kind
import io.github.joynix28.waveout.sound.Outputs
import io.github.joynix28.waveout.sound.Part
import io.github.joynix28.waveout.sound.Program
import io.github.joynix28.waveout.sound.Step
import io.github.joynix28.waveout.sound.Target
import io.github.joynix28.waveout.sound.Volume
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun test(id: String, t: Target) = Program(id, Kind.OWN, listOf(Step(Part.TONE, 0.5, 440.0), Step(Part.TONE, 0.5, 660.0), Step(Part.TONE, 1.5, 880.0, 880.0)), 3, t, Buzz.OFF)
private val sweepTest = Program("test-sweep", Kind.OWN, listOf(Step(Part.TONE, 20.0, 100.0, 12000.0)), 20, buzz = Buzz.OFF)

/** Vérifier à l'oreille, puis au micro : avant et après un nettoyage. */
@Composable
fun CheckPage() {
    val ctx = LocalContext.current; val s = ctx.app.settings; val now by Session.calm.collectAsStateWithLifecycle(Session.now.value); val scope = rememberCoroutineScope(); val c = MaterialTheme.colorScheme
    val swapped by s.swapped.flow.collectAsStateWithLifecycle(); val reference by s.reference.flow.collectAsStateWithLifecycle()
    fun id() = now.program?.id.takeIf { now.phase != Phase.IDLE }
    fun toggle(p: Program) { if (id() == p.id) Session.stop() else Session.startLoose(ctx, p, p.seconds) }
    var busy by remember { mutableStateOf<Target?>(null) }; var results by remember { mutableStateOf<Map<Target, Ear.Result?>>(emptyMap()) }; var refused by remember { mutableStateOf(false) }
    fun measure() { if (busy != null || now.phase != Phase.IDLE) return; results = emptyMap(); scope.launch {
        val volume = Volume(ctx); val out = LinkedHashMap<Target, Ear.Result?>()
        for (t in listOf(Target.BOTTOM, Target.TOP)) { busy = t; out[t] = withContext(Dispatchers.IO) { volume.raise(t, 70); try { Ear(ctx).measure(t, s.swapped.value, 0.85f) } finally { volume.restore() } }; results = out.toMap() }
        busy = null
    } }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) measure() else refused = true }

    Page(stringResource(R.string.tab_check), stringResource(R.string.check_sub)) {
        Block(title = stringResource(R.string.by_ear)) {
            Small(stringResource(R.string.by_ear_sub))
            listOf(Target.BOTTOM, Target.TOP, Target.EARPIECE).filter { it != Target.EARPIECE || Outputs.hasEarpiece(ctx) }.forEach { t ->
                val on = id() == "test-$t"
                Row(verticalAlignment = Alignment.CenterVertically) { Badge(t.icon); Text(stringResource(t.label), Modifier.weight(1f).padding(horizontal = 14.dp), style = MaterialTheme.typography.titleMedium); RoundButton(if (on) R.drawable.ic_close else R.drawable.ic_play_arrow, stringResource(if (on) R.string.stop else R.string.listen) + " " + stringResource(t.label), color = if (on) c.errorContainer else c.primaryContainer, on = if (on) c.onErrorContainer else c.onPrimaryContainer) { toggle(test("test-$t", t)) } }
            }
            Toggle(stringResource(R.string.swapped), stringResource(R.string.swapped_sub), swapped) { s.swapped.value = it; Session.control.swapped = it }
        }
        Block(title = stringResource(R.string.by_mic)) {
            Small(stringResource(R.string.by_mic_sub))
            if (refused) Note(stringResource(R.string.mic_refused), R.drawable.ic_mic, true)
            if (busy != null) { Small(stringResource(R.string.measuring) + " " + stringResource(busy!!.label)); LinearProgressIndicator(Modifier.fillMaxWidth()) }
            val ref = remember(reference) { Reference.read(reference) }
            results.forEach { (t, r) ->
                Text(stringResource(t.label), style = MaterialTheme.typography.titleSmall)
                if (r == null) Small(stringResource(R.string.measure_failed)) else {
                    Bars(r.levels, ref[t])
                    Small(if (!r.clear) stringResource(R.string.measure_noise) else ref[t]?.let { verdict(r.levels, it) }?.let { stringResource(it) } ?: stringResource(R.string.measure_first))
                }
            }
            BigButton(stringResource(R.string.measure), R.drawable.ic_mic, Modifier.fillMaxWidth(), enabled = busy == null && now.phase == Phase.IDLE) { if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) measure() else ask.launch(Manifest.permission.RECORD_AUDIO) }
            if (busy == null && results.values.any { it?.clear == true }) SoftButton(stringResource(R.string.save_reference), R.drawable.ic_check, Modifier.fillMaxWidth()) { s.reference.value = Reference.write(ref + results.filterValues { it?.clear == true }.mapValues { it.value!!.levels }) }
            Small(stringResource(R.string.mic_private))
        }
        Block(title = stringResource(R.string.hearing)) {
            Small(stringResource(R.string.hearing_sub)); val on = id() == sweepTest.id
            if (on) { val live by Session.now.collectAsStateWithLifecycle(); Text(hzText(live.hz), style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"), color = c.primary); WaveLine(Modifier, { live.hz }, { 0.6f }) }
            SoftButton(stringResource(if (on) R.string.stop else R.string.listen), if (on) R.drawable.ic_close else R.drawable.ic_play_arrow, Modifier.fillMaxWidth()) { toggle(sweepTest) }
        }
    }
}

private object Reference {
    fun read(t: String): Map<Target, List<Float>> = t.lines().mapNotNull { l -> val p = l.split('='); val k = Target.entries.firstOrNull { it.name == p[0] }; val v = p.getOrNull(1)?.split(',')?.mapNotNull { it.toFloatOrNull() }; if (k != null && v?.size == Ear.notes.size) k to v else null }.toMap()
    fun write(m: Map<Target, List<Float>>) = m.entries.joinToString("\n") { (k, v) -> k.name + "=" + v.joinToString(",") }
}

/** L'eau étouffe surtout au-dessus de 1 000 Hz : c'est cette perte que l'on regarde. */
private fun verdict(now: List<Float>, before: List<Float>): Int {
    val lost = Ear.notes.indices.filter { Ear.notes[it] >= 1000 }.map { before[it] - now[it] }.average()
    return if (lost > 8) R.string.verdict_bad else if (lost > 3.5) R.string.verdict_some else R.string.verdict_good
}

@Composable
private fun Bars(now: List<Float>, before: List<Float>?) {
    val c = MaterialTheme.colorScheme; val say = Ear.notes.indices.joinToString { "${Ear.notes[it].roundToInt()} Hz ${now[it].roundToInt()} dB" }
    Canvas(Modifier.fillMaxWidth().height(110.dp).semantics { contentDescription = say }) {
        val w = size.width / now.size; val top = maxOf(now.max(), before?.max() ?: -200f) + 3; val low = top - 60
        fun h(v: Float) = ((v - low) / (top - low)).coerceIn(0.02f, 1f) * size.height
        now.forEachIndexed { i, v ->
            before?.let { drawRoundRect(c.outlineVariant, Offset(i * w + w * 0.12f, size.height - h(it[i])), Size(w * 0.76f, h(it[i])), CornerRadius(w * 0.2f)) }
            drawRoundRect(c.primary, Offset(i * w + w * 0.26f, size.height - h(v)), Size(w * 0.48f, h(v)), CornerRadius(w * 0.2f))
        }
    }
}
