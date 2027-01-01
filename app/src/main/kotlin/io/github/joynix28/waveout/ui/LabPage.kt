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
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import io.github.joynix28.waveout.data.Lab
import io.github.joynix28.waveout.data.Shape
import io.github.joynix28.waveout.session.Phase
import io.github.joynix28.waveout.session.Session
import io.github.joynix28.waveout.sound.Droplet
import io.github.joynix28.waveout.sound.Pcm
import io.github.joynix28.waveout.sound.Target
import io.github.joynix28.waveout.sound.Wav
import io.github.joynix28.waveout.sound.Wave
import io.github.joynix28.waveout.widget.Widgets
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun toUnit(hz: Float) = (ln(hz / 20f) / ln(1000f)).coerceIn(0f, 1f)
private fun toHz(u: Float) = 20f * 1000f.pow(u.coerceIn(0f, 1f))
private fun tidy(hz: Float) = if (hz < 1000) hz.roundToInt().toFloat() else if (hz < 5000) (hz / 5).roundToInt() * 5f else (hz / 20).roundToInt() * 20f

/** Le labo : composer un son, et l'entendre changer pendant qu'on le règle. */
@Composable
fun LabPage() {
    val ctx = LocalContext.current; val s = ctx.app.settings; val now by Session.now.collectAsStateWithLifecycle(); val calm by Session.calm.collectAsStateWithLifecycle(Session.now.value); val scope = rememberCoroutineScope()
    val hz by s.labHz.flow.collectAsStateWithLifecycle(); val to by s.labTo.flow.collectAsStateWithLifecycle(); val wave by s.labWave.flow.collectAsStateWithLifecycle(); val shape by s.labShape.flow.collectAsStateWithLifecycle()
    val pulse by s.labPulse.flow.collectAsStateWithLifecycle(); val duty by s.labDuty.flow.collectAsStateWithLifecycle(); val period by s.labPeriod.flow.collectAsStateWithLifecycle(); val seconds by s.labSeconds.flow.collectAsStateWithLifecycle()
    val rate by s.rate.flow.collectAsStateWithLifecycle(); val pcm by s.pcm.flow.collectAsStateWithLifecycle(); val target by s.target.flow.collectAsStateWithLifecycle()
    val mine = calm.phase != Phase.IDLE && calm.program?.id == Lab.ID
    var typing by remember { mutableStateOf(false) }; var naming by remember { mutableStateOf(false) }
    LaunchedEffect(hz, to, wave, shape, pulse, duty, period, mine) { if (mine) Session.live(Lab.step(s)) }
    fun play() { if (mine) Session.stop() else Session.startLoose(ctx, Lab.program(s), seconds) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/wav")) { uri ->
        if (uri != null) scope.launch { val ok = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openOutputStream(uri)!!.buffered().use { Wav.write(it, Lab.program(s), if (seconds == 0) 30 else seconds, s.rate.value, s.pcm.value, 0.9f) } }.isSuccess }; Toast.makeText(ctx, if (ok) R.string.saved else R.string.failed, Toast.LENGTH_SHORT).show() }
    }
    Page(stringResource(R.string.tab_lab), stringResource(R.string.lab_sub)) {
        Block {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Dial(hz, mine, { typing = true }) { s.labHz.value = tidy(it) } }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                RoundButton(R.drawable.ic_minus, stringResource(R.string.less), Modifier, 52.dp) { s.labHz.value = (hz - if (hz > 2000) 50 else if (hz > 500) 5 else 1).coerceAtLeast(20f) }
                BigButton(stringResource(if (mine) R.string.stop else R.string.listen), if (mine) R.drawable.ic_close else R.drawable.ic_play_arrow, Modifier.weight(1f)) { play() }
                RoundButton(R.drawable.ic_add, stringResource(R.string.greater), Modifier, 52.dp) { s.labHz.value = (hz + if (hz >= 2000) 50 else if (hz >= 500) 5 else 1).coerceAtMost(20000f) }
            }
            WaveLine(Modifier, { if (mine) now.hz else hz }, { if (mine) s.power.value else 0.12f })
            Chips(listOf(100, 165, 220, 440, 800, 1000, 3000, 8000, 15000), hz.roundToInt(), { hzText(it.toFloat()) }) { s.labHz.value = it.toFloat() }
        }
        Block(title = stringResource(R.string.waveform)) { Chips(Wave.entries, wave, { stringResource(it.label) }) { s.labWave.value = it } }
        Block(title = stringResource(R.string.rhythm)) {
            Chips(Shape.entries, shape, { stringResource(it.label) }) { s.labShape.value = it }
            if (shape == Shape.PULSE) { Knob(stringResource(R.string.pulses), stringResource(R.string.per_second, String.format(Locale.getDefault(), "%.1f", pulse)), pulse, 0.5f..20f) { s.labPulse.value = (it * 2).roundToInt() / 2f }; Knob(stringResource(R.string.duty), percent(duty), duty, 0.1f..0.95f) { s.labDuty.value = it } }
            if (shape == Shape.SWEEP) { Knob(stringResource(R.string.sweep_to), hzText(to), toUnit(to)) { s.labTo.value = tidy(toHz(it)) }; Knob(stringResource(R.string.sweep_time), "${String.format(Locale.getDefault(), "%.1f", period)} s", period, 0.5f..20f) { s.labPeriod.value = (it * 2).roundToInt() / 2f } }
        }
        SpeakerBlock(mine)
        PowerBlock()
        Block(title = stringResource(R.string.duration)) { Chips(listOf(0, 10, 30, 60, 120, 300, 600), seconds, { if (it == 0) stringResource(R.string.endless) else clockText(it.toFloat()) }) { s.labSeconds.value = it } }
        DropletBlock { s.labHz.value = tidy(it); if (!mine) play() }
        Block(title = stringResource(R.string.pcm)) {
            Small(stringResource(R.string.pcm_sub))
            Chips(listOf(44100, 48000, 96000, 192000), rate, { String.format(Locale.getDefault(), if (it % 1000 == 0) "%.0f kHz" else "%.1f kHz", it / 1000f) }) { s.rate.value = it }
            Chips(Pcm.entries, pcm, { when (it) { Pcm.INT16 -> "PCM 16 bits"; Pcm.INT24 -> "PCM 24 bits"; Pcm.FLOAT -> "PCM 32 bits float" } }) { s.pcm.value = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftButton(stringResource(R.string.save_program), R.drawable.ic_star, Modifier.weight(1f)) { naming = true }
            SoftButton(stringResource(R.string.export_wav), R.drawable.ic_download, Modifier.weight(1f)) { export.launch("waveout-${hz.roundToInt()}Hz.wav") }
        }
    }
    if (typing) Ask(stringResource(R.string.frequency), hz.roundToInt().toString(), true, { typing = false }) { t -> t.replace(',', '.').toFloatOrNull()?.let { s.labHz.value = it.coerceIn(20f, 20000f) }; Widgets.refresh(ctx.app) }
    if (naming) Ask(stringResource(R.string.name_it), "", false, { naming = false }) { t -> if (t.isNotBlank()) { ctx.app.store.save(Lab.program(s, "own-" + UUID.randomUUID(), t.trim().take(40), if (seconds == 0) 60 else seconds)); Toast.makeText(ctx, R.string.saved, Toast.LENGTH_SHORT).show() } }
}

/** Une molette : on tourne autour, des graves à gauche aux aigus à droite. */
@Composable
private fun Dial(hz: Float, running: Boolean, onType: () -> Unit, onTurn: (Float) -> Unit) {
    val c = MaterialTheme.colorScheme; val turn by rememberUpdatedState(onTurn); val at by rememberUpdatedState(hz); val haptic = LocalHapticFeedback.current; val name = stringResource(R.string.frequency); val clock = rememberClock(running)
    Box(Modifier.widthIn(max = 280.dp).fillMaxWidth(0.86f).aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier.fillMaxSize().semantics { contentDescription = name; stateDescription = "${at.roundToInt()} Hz"; progressBarRangeInfo = ProgressBarRangeInfo(toUnit(at), 0f..1f); setProgress { turn(toHz(it)); true } }
                .pointerInput(Unit) {
                    var last = 0f; var u = 0f; var tick = 0
                    fun angle(o: Offset) = atan2(o.y - size.height / 2f, o.x - size.width / 2f)
                    detectDragGestures(onDragStart = { last = angle(it); u = toUnit(at); tick = (u * 40).toInt() }) { ch, _ ->
                        ch.consume(); val a = angle(ch.position); var d = a - last; if (d > PI) d -= 2 * PI.toFloat(); if (d < -PI) d += 2 * PI.toFloat(); last = a
                        u = (u + d / (1.5f * PI.toFloat())).coerceIn(0f, 1f); turn(toHz(u)); val k = (u * 40).toInt(); if (k != tick) { tick = k; haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) }
                    }
                },
        ) {
            val w = 18.dp.toPx(); val o = Offset(w, w); val z = Size(size.width - 2 * w, size.height - 2 * w); val u = toUnit(hz); val r = z.width / 2; val mid = Offset(size.width / 2, size.height / 2)
            if (running) for (i in 0..2) { val p = (clock.floatValue * 0.8f + i / 3f) % 1f; drawCircle(c.primary.copy(alpha = 0.16f * (1 - p)), r * (0.55f + 0.45f * p), mid) }
            drawArc(c.surfaceContainerHighest, 135f, 270f, false, o, z, style = Stroke(w, cap = StrokeCap.Round))
            drawArc(c.primary, 135f, 270f * u, false, o, z, style = Stroke(w, cap = StrokeCap.Round))
            for (m in listOf(20f, 50f, 100f, 200f, 500f, 1000f, 2000f, 5000f, 10000f, 20000f)) { val a = (135 + 270 * toUnit(m)) * PI.toFloat() / 180; drawLine(c.outline, mid + Offset(cos(a), sin(a)) * (r - w * 1.1f), mid + Offset(cos(a), sin(a)) * (r - w * 1.6f), 2.dp.toPx(), StrokeCap.Round) }
            val a = (135 + 270 * u) * PI.toFloat() / 180; val k = mid + Offset(cos(a), sin(a)) * r
            drawCircle(c.surface, w * 0.85f, k); drawCircle(c.primary, w * 0.85f, k, style = Stroke(3.dp.toPx()))
        }
        androidx.compose.material3.Surface(onClick = onType, color = androidx.compose.ui.graphics.Color.Transparent, shape = MaterialTheme.shapes.medium) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(hzText(hz), style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum")); Small(stringResource(when { hz < 250 -> R.string.zone_low; hz < 2000 -> R.string.zone_mid; hz < 8000 -> R.string.zone_high; else -> R.string.zone_top })) }
        }
    }
}

/** La taille d'une goutte donne la fréquence qui la secoue le mieux. */
@Composable
private fun DropletBlock(onUse: (Float) -> Unit) {
    var mm by remember { mutableFloatStateOf(0.8f) }; val c = MaterialTheme.colorScheme; val hz = Droplet.hz(mm.toDouble()).toFloat()
    Block(title = stringResource(R.string.droplet)) {
        Small(stringResource(R.string.droplet_sub))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(72.dp)) { val k = (0.16f + 0.84f * mm / 2.5f); val p = dropPath(size.width * k * 0.8f, size.height * k); p.translate(Offset((size.width - size.width * k * 0.8f) / 2, (size.height - size.height * k) / 2)); drawPath(p, c.primary) }
            Column(Modifier.weight(1f).padding(start = 14.dp)) { Knob(stringResource(R.string.diameter), String.format(Locale.getDefault(), "%.1f mm", mm * 2), mm, 0.2f..2.5f) { mm = it } }
        }
        SoftButton(stringResource(R.string.try_hz, hzText(hz)), R.drawable.ic_play_arrow, Modifier.fillMaxWidth()) { onUse(hz) }
    }
}

@Composable
private fun Ask(title: String, first: String, number: Boolean, onClose: () -> Unit, onOk: (String) -> Unit) {
    var t by remember { mutableStateOf(first) }
    fun ok() { onOk(t); onClose() }
    AlertDialog(onClose, { TextButton({ ok() }) { Text(stringResource(R.string.ok)) } }, dismissButton = { TextButton(onClose) { Text(stringResource(R.string.cancel)) } }, title = { Text(title) }, text = {
        OutlinedTextField(t, { t = it.take(40) }, singleLine = true, suffix = if (number) { { Text("Hz") } } else null, keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Decimal else KeyboardType.Text, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { ok() }))
    })
}
