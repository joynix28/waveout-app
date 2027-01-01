// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.joynix28.waveout.R
import io.github.joynix28.waveout.app
import io.github.joynix28.waveout.session.Now
import io.github.joynix28.waveout.session.Phase
import io.github.joynix28.waveout.session.Session
import io.github.joynix28.waveout.sound.Buzz
import io.github.joynix28.waveout.sound.End
import io.github.joynix28.waveout.sound.Outputs
import io.github.joynix28.waveout.sound.Program
import io.github.joynix28.waveout.sound.Programs
import io.github.joynix28.waveout.sound.Target
import io.github.joynix28.waveout.widget.Times
import io.github.joynix28.waveout.widget.Widgets
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** Lance une séance. La première fois, demande à montrer le chrono dans la notification ; un refus n'empêche rien. */
@Composable
fun rememberStart(): (String?, Int?) -> Unit {
    val ctx = LocalContext.current; var wait by remember { mutableStateOf<Pair<String?, Int?>?>(null) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { wait?.let { (p, s) -> Session.start(ctx, p, s) }; wait = null }
    return { p, s ->
        val seen = ctx.getSharedPreferences("restore", 0)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED && !seen.getBoolean("asked", false)) { seen.edit().putBoolean("asked", true).apply(); wait = p to s; ask.launch(Manifest.permission.POST_NOTIFICATIONS) } else Session.start(ctx, p, s)
    }
}

/** L'accueil : une goutte, trois façons de nettoyer, les réglages qui comptent, et un grand bouton. */
@Composable
fun Clean() {
    val ctx = LocalContext.current; val s = ctx.app.settings; val start = rememberStart()
    val id by s.program.flow.collectAsStateWithLifecycle(); val seconds by s.seconds.flow.collectAsStateWithLifecycle(); val own by ctx.app.store.own.collectAsStateWithLifecycle()
    val p = remember(id, own) { ctx.app.store.find(id) ?: Programs.water }
    val worn = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { worn.value = Outputs.wornConnected(ctx); delay(2000) } }
    BoxWithConstraints {
        val wide = maxWidth >= 840.dp
        Page(stringResource(R.string.app_name), stringResource(R.string.clean_sub)) {
            if (worn.value) Note(stringResource(R.string.warn_headphones), R.drawable.ic_headphones, true)
            val hero: @Composable (Modifier) -> Unit = { m ->
                Column(m, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    WaterDrop(Modifier.height(230.dp), { 0.72f }, false, { 0f })
                    if (!wide) BigButton(stringResource(R.string.start) + " · " + clockText(seconds.toFloat()), R.drawable.ic_play_arrow, Modifier.fillMaxWidth()) { start(null, null) }
                }
            }
            val choice: @Composable (Modifier) -> Unit = { m ->
                Column(m, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    val three = listOf(Programs.water, Programs.dust, Programs.full); val pick = { x: Program -> s.program.value = x.id; s.seconds.value = x.seconds; Widgets.refresh(ctx.app) }
                    // En grand texte, l'une sous l'autre : aucun mot n'est coupé.
                    if (LocalDensity.current.fontScale > 1.3f) three.forEach { x -> Pick(x, x.id == id, Modifier.fillMaxWidth()) { pick(x) } }
                    else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { three.forEach { x -> Pick(x, x.id == id, Modifier.weight(1f)) { pick(x) } } }
                    Small(p.name() + " — " + stringResource(p.about))
                    // En paysage, le bouton reste à l'écran sans défiler.
                    if (wide) BigButton(stringResource(R.string.start) + " · " + clockText(seconds.toFloat()), R.drawable.ic_play_arrow, Modifier.fillMaxWidth()) { start(null, null) }
                }
            }
            if (wide) Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) { hero(Modifier.weight(1f)); choice(Modifier.weight(1f)) } else { hero(Modifier.fillMaxWidth()); choice(Modifier.fillMaxWidth()) }
            SpeakerBlock(false); DurationBlock(); PowerBlock(); BuzzBlock()
            Small(stringResource(R.string.warn_ears))
        }
    }
}

@Composable
private fun Pick(p: Program, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme; val back by animateColorAsState(if (on) c.primaryContainer else c.surfaceContainer, Springs.fade(), label = "pick")
    Surface(selected = on, onClick = onClick, modifier = modifier.heightIn(min = 104.dp), shape = MaterialTheme.shapes.large, color = back, border = if (on) androidx.compose.foundation.BorderStroke(2.dp, c.primary) else null) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Badge(p.icon, 40.dp, if (on) c.primary else c.surfaceContainerHighest, if (on) c.onPrimary else c.onSurface)
            Text(p.name(), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp), maxLines = 2)
        }
    }
}

@Composable
fun SpeakerBlock(running: Boolean) {
    val ctx = LocalContext.current; val target by ctx.app.settings.target.flow.collectAsStateWithLifecycle(); val ear = remember { Outputs.hasEarpiece(ctx) }
    fun pick(t: Target) { Session.aim(ctx, t); Widgets.refresh(ctx.app) }
    Block(title = stringResource(R.string.speaker)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PhoneSketch(target, running, Modifier.height(170.dp)) { pick(it) }
            Column(Modifier.padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { Text(stringResource(target.label), style = MaterialTheme.typography.titleMedium); Small(stringResource(when (target) { Target.ALL -> R.string.td_all; Target.BOTTOM -> R.string.td_bottom; Target.TOP -> R.string.td_top; Target.EARPIECE -> R.string.td_earpiece; Target.ALTERNATE -> R.string.td_alternate; Target.EVERYWHERE -> R.string.td_everywhere })) }
        }
        Chips(Target.entries, target, { stringResource(it.label) }, { it.icon }, { ear || it != Target.EARPIECE }) { pick(it) }
    }
}

@Composable
private fun DurationBlock() {
    val ctx = LocalContext.current; val s = ctx.app.settings; val seconds by s.seconds.flow.collectAsStateWithLifecycle()
    Block(title = stringResource(R.string.duration)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RoundButton(R.drawable.ic_minus, stringResource(R.string.less), Modifier, 52.dp) { s.seconds.value = (seconds - if (seconds > 60) 30 else 5).coerceAtLeast(5) }
            AnimatedContent(clockText(seconds.toFloat()), Modifier.weight(1f), contentAlignment = Alignment.Center, label = "time") { Text(it, Modifier.fillMaxWidth(), style = MaterialTheme.typography.displayMedium, textAlign = TextAlign.Center) }
            RoundButton(R.drawable.ic_add, stringResource(R.string.greater), Modifier, 52.dp) { s.seconds.value = (seconds + if (seconds >= 60) 30 else 5).coerceAtMost(1800) }
        }
        Chips(Times.all, seconds, { clockText(it.toFloat()) }) { s.seconds.value = it }
        DisposableEffect(Unit) { onDispose { Widgets.refresh(ctx.app) } }
    }
}

@Composable
fun PowerBlock() {
    val ctx = LocalContext.current; val s = ctx.app.settings
    val power by s.power.flow.collectAsStateWithLifecycle(); val boost by s.boost.flow.collectAsStateWithLifecycle(); val raise by s.raise.flow.collectAsStateWithLifecycle(); val to by s.raiseTo.flow.collectAsStateWithLifecycle()
    Block(title = stringResource(R.string.loudness)) {
        Knob(stringResource(R.string.power), percent(power), power, onDone = { Widgets.refresh(ctx.app) }) { Session.power(ctx, it) }
        Small(stringResource(R.string.power_sub))
        Toggle(stringResource(R.string.raise), stringResource(R.string.raise_sub), raise) { s.raise.value = it }
        if (raise) Knob(stringResource(R.string.raise_to), "$to %", to / 100f, 0.05f..1f) { s.raiseTo.value = (it * 100).roundToInt() }
        Knob(stringResource(R.string.boost), if (boost == 0f) stringResource(R.string.buzz_off) else percent(boost), boost) { s.boost.value = if (it < 0.03f) 0f else it; Session.control.boost = s.boost.value }
        if (boost > 0) Note(stringResource(R.string.boost_warn), R.drawable.ic_warning, true)
    }
}

@Composable
private fun BuzzBlock() {
    val ctx = LocalContext.current; val s = ctx.app.settings; val b by s.buzz.flow.collectAsStateWithLifecycle()
    Block(title = stringResource(R.string.vibration)) { Chips(Buzz.entries, b, { stringResource(it.label) }) { s.buzz.value = it; Widgets.refresh(ctx.app) }; Small(stringResource(R.string.buzz_sub)) }
}

/** La séance en grand : le chrono, ce qui se passe, et de quoi régler sans l'arrêter. */
@Composable
fun Playing(onSmall: () -> Unit) {
    val now by Session.now.collectAsStateWithLifecycle()
    val ctx = LocalContext.current; val s = ctx.app.settings; val view = LocalView.current; val c = MaterialTheme.colorScheme
    val power by s.power.flow.collectAsStateWithLifecycle(); val keep by s.keepOn.flow.collectAsStateWithLifecycle(); val live by rememberUpdatedState(now); val force by rememberUpdatedState(power)
    DisposableEffect(keep) { view.keepScreenOn = keep; onDispose { view.keepScreenOn = false } }
    val paused = now.phase == Phase.PAUSED; val p = now.program ?: Programs.water
    val around by animateFloatAsState(now.progress, label = "ring")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.safeDrawing).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RoundButton(R.drawable.ic_arrow_back, stringResource(R.string.reduce), onClick = onSmall)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(p.name(), style = MaterialTheme.typography.titleLarge); Small(stringResource(if (paused) R.string.paused else now.part.label), Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        }
        Box(Modifier.padding(top = 18.dp).widthIn(max = 340.dp).fillMaxWidth(0.86f).height(330.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(310.dp)) {
                val w = 12.dp.toPx(); val o = Offset(w, w); val z = Size(size.width - w * 2, size.height - w * 2)
                drawArc(c.surfaceContainerHighest, -90f, 360f, false, o, z, style = Stroke(w))
                if (now.total > 0) drawArc(c.primary, -90f, 360f * (1 - around), false, o, z, style = Stroke(w, cap = StrokeCap.Round))
            }
            WaterDrop(Modifier.height(232.dp), { if (live.total > 0) 1f - live.progress * 0.94f else 0.7f }, !paused, { force })
        }
        Text(if (now.total > 0) clockText(now.left) else clockText(now.elapsed), style = MaterialTheme.typography.displayLarge, modifier = Modifier.padding(top = 8.dp))
        Text(if (now.hz > 0 && !p.silent && now.part != io.github.joynix28.waveout.sound.Part.REST) hzText(now.hz) else "—", style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = c.primary)
        WaveLine(Modifier.padding(vertical = 6.dp), { if (live.phase == Phase.RUNNING) live.hz else 0f }, { force })
        Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundButton(R.drawable.ic_close, stringResource(R.string.stop), Modifier, 64.dp, c.errorContainer, c.onErrorContainer) { Session.stop() }
            RoundButton(if (paused) R.drawable.ic_play_arrow else R.drawable.ic_pause, stringResource(if (paused) R.string.resume else R.string.pause), Modifier, 84.dp, c.primary, c.onPrimary) { Session.pause() }
            RoundButton(R.drawable.ic_add, stringResource(R.string.more_time), Modifier, 64.dp, enabled = now.total > 0) { Session.more(30) }
        }
        Column(Modifier.widthIn(max = 640.dp).padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (now.outputs.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.CenterHorizontally)) { Icon(painterResource(R.drawable.ic_verified), null, Modifier.size(20.dp), tint = c.primary); Small(stringResource(R.string.real_output) + " " + now.outputs.distinct().map { stringResource(outputName(it)) }.joinToString(" + "), Modifier.padding(start = 8.dp)) }
            Block { Knob(stringResource(R.string.power), percent(power), power) { Session.power(ctx, it) } }
            Block(title = stringResource(R.string.speaker)) { val ear = remember { Outputs.hasEarpiece(ctx) }; Chips(Target.entries, now.target, { stringResource(it.label) }, { it.icon }, { ear || it != Target.EARPIECE }) { Session.aim(ctx, it) } }
            Block { ProgramCurve(p, Modifier, { if (p.cycle > 0) ((live.elapsed / p.cycle) % 1.0).toFloat() else -1f }) }
            Small(stringResource(R.string.tip_1), Modifier.padding(bottom = 20.dp))
        }
    }
}

/** La fin : ce qui a été fait, et la suite logique. */
@Composable
fun Done(e: Now, onClose: () -> Unit) {
    val start = rememberStart(); val good = e.end == End.DONE
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Spacer(Modifier.height(30.dp))
        WaterDrop(Modifier.height(210.dp), { if (good) 0.05f else 0.4f }, false, { 0f })
        Text(stringResource(when (e.end) { End.DONE -> R.string.done_title; End.HEADPHONES -> R.string.done_headphones; End.FAILED -> R.string.done_failed; else -> R.string.done_stopped }), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Body(stringResource(when (e.end) { End.HEADPHONES -> R.string.warn_headphones; End.FAILED -> R.string.done_failed_sub; else -> R.string.done_sub }), Modifier.widthIn(max = 480.dp))
        Column(Modifier.widthIn(max = 480.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BigButton(stringResource(R.string.again), R.drawable.ic_repeat, Modifier.fillMaxWidth()) { start(e.program?.id, e.total.toInt()) }
            SoftButton(stringResource(R.string.close), R.drawable.ic_check, Modifier.fillMaxWidth(), onClick = onClose)
        }
    }
}
