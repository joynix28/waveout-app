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
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import io.github.joynix28.waveout.BuildConfig
import io.github.joynix28.waveout.Languages
import io.github.joynix28.waveout.data.Look
import io.github.joynix28.waveout.power.Power
import io.github.joynix28.waveout.widget.Widgets
import io.github.joynix28.waveout.widget.week
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class Sub { NONE, JOURNAL, AID, SCIENCE, WIDGETS, LOOK, SESSION, SHIZUKU, ABOUT }

@Composable
fun MorePage(here: Boolean) {
    var sub by rememberSaveable { mutableStateOf(Sub.NONE) }
    BackHandler(here && sub != Sub.NONE) { sub = Sub.NONE }
    AnimatedContent(sub, transitionSpec = { val d = if (targetState == Sub.NONE) -1 else 1; (slideInHorizontally(Springs.move()) { it / 5 * d } + fadeIn(Springs.fade())) togetherWith (slideOutHorizontally(Springs.move()) { -it / 5 * d } + fadeOut(Springs.fade())) }, label = "more") { at ->
        val back = { sub = Sub.NONE }
        when (at) { Sub.NONE -> Home { sub = it }; Sub.JOURNAL -> Journal(back); Sub.AID -> Aid(back); Sub.SCIENCE -> Science(back); Sub.WIDGETS -> WidgetsPage(back); Sub.LOOK -> LookPage(back); Sub.SESSION -> SessionPage(back); Sub.SHIZUKU -> ShizukuPage(back); Sub.ABOUT -> About(back) }
    }
}

@Composable
private fun Home(go: (Sub) -> Unit) {
    val ctx = LocalContext.current
    Page(stringResource(R.string.tab_more)) {
        Block { Line(R.drawable.ic_shield, stringResource(R.string.aid), stringResource(R.string.aid_sub)) { go(Sub.AID) }; Line(R.drawable.ic_touch_app, stringResource(R.string.tutorial), stringResource(R.string.tutorial_sub)) { ctx.app.settings.welcomed.value = false }; Line(R.drawable.ic_waves, stringResource(R.string.science), stringResource(R.string.science_sub)) { go(Sub.SCIENCE) } }
        Block { Line(R.drawable.ic_history, stringResource(R.string.journal), stringResource(R.string.journal_sub)) { go(Sub.JOURNAL) }; Line(R.drawable.ic_widgets, stringResource(R.string.widgets), stringResource(R.string.widgets_sub, Widgets.all.size)) { go(Sub.WIDGETS) } }
        Block { Line(R.drawable.ic_palette, stringResource(R.string.look), stringResource(R.string.look_sub)) { go(Sub.LOOK) }; Line(R.drawable.ic_settings, stringResource(R.string.session), stringResource(R.string.session_sub)) { go(Sub.SESSION) }; Line(R.drawable.ic_bolt, stringResource(R.string.shizuku), stringResource(R.string.shizuku_sub)) { go(Sub.SHIZUKU) } }
        Block { Line(R.drawable.ic_info, stringResource(R.string.about), "WaveOut " + BuildConfig.VERSION_NAME) { go(Sub.ABOUT) } }
    }
}

@Composable
private fun Journal(back: () -> Unit) {
    val ctx = LocalContext.current; val past by ctx.app.store.past.collectAsStateWithLifecycle(); val c = MaterialTheme.colorScheme; var sure by remember { mutableStateOf(false) }
    Page(stringResource(R.string.journal), if (past.isEmpty()) stringResource(R.string.journal_empty) else null, back, stringResource(R.string.back)) {
        if (past.isNotEmpty()) {
            val days = remember(past) { week(past.map { it.at to it.seconds }) }; val say = stringResource(R.string.w_week) + " " + clockText(days.sum().toFloat())
            Block(title = stringResource(R.string.w_week)) {
                Canvas(Modifier.fillMaxWidth().height(110.dp).semantics { contentDescription = say }) { val w = size.width / 7; val top = days.max().coerceAtLeast(60); days.forEachIndexed { i, d -> val x = i * w + w * 0.2f; drawRoundRect(c.surfaceContainerHighest, Offset(x, 0f), Size(w * 0.6f, size.height), CornerRadius(w * 0.25f)); if (d > 0) { val h = (size.height * d / top).coerceAtLeast(w * 0.5f); drawRoundRect(c.primary, Offset(x, size.height - h), Size(w * 0.6f, h), CornerRadius(w * 0.25f)) } } }
                Row { Column(Modifier.weight(1f)) { Text(past.size.toString(), style = MaterialTheme.typography.headlineMedium); Small(stringResource(R.string.sessions)) }; Column(Modifier.weight(1f)) { Text(clockText(past.sumOf { it.seconds }.toFloat()), style = MaterialTheme.typography.headlineMedium); Small(stringResource(R.string.total_time)) } }
            }
            val f = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
            Block { past.take(60).forEach { p -> Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) { val g = ctx.app.store.find(p.program); Badge(g?.icon ?: R.drawable.ic_drop, 40.dp); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(p.title ?: g?.name() ?: p.program, style = MaterialTheme.typography.titleSmall); Small(f.format(Date(p.at))) }; Text(clockText(p.seconds.toFloat()), style = MaterialTheme.typography.titleSmall, color = if (p.done) c.primary else c.onSurfaceVariant) } } }
            TextButton({ if (sure) ctx.app.store.clearPast() else sure = true }) { Text(stringResource(if (sure) R.string.clear_sure else R.string.clear), color = c.error) }
        }
    }
}

@Composable
private fun Steps(vararg all: Int) = all.forEachIndexed { i, t -> Row(verticalAlignment = Alignment.Top) { Box(Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) { Text("${i + 1}", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleSmall) }; Body(stringResource(t), Modifier.padding(start = 14.dp, top = 3.dp)) } }

@Composable
private fun Aid(back: () -> Unit) = Page(stringResource(R.string.aid), stringResource(R.string.aid_sub), back, stringResource(R.string.back)) {
    Block(title = stringResource(R.string.aid_do)) { Steps(R.string.aid_1, R.string.aid_2, R.string.aid_3, R.string.aid_4, R.string.aid_5) }
    Block(title = stringResource(R.string.aid_dont), color = MaterialTheme.colorScheme.errorContainer) { listOf(R.string.aid_no_1, R.string.aid_no_2, R.string.aid_no_3, R.string.aid_no_4).forEach { Row { Icon(painterResource(R.drawable.ic_close), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onErrorContainer); Text(stringResource(it), Modifier.padding(start = 10.dp), color = MaterialTheme.colorScheme.onErrorContainer) } } }
    Note(stringResource(R.string.aid_limits), R.drawable.ic_info)
}

@Composable
private fun Science(back: () -> Unit) {
    val ctx = LocalContext.current
    Page(stringResource(R.string.science), stringResource(R.string.science_sub), back, stringResource(R.string.back)) {
        listOf(R.string.sci_1_t to R.string.sci_1, R.string.sci_2_t to R.string.sci_2, R.string.sci_3_t to R.string.sci_3, R.string.sci_4_t to R.string.sci_4, R.string.sci_5_t to R.string.sci_5).forEach { (t, b) -> Block(title = stringResource(t)) { Body(stringResource(b)) } }
        SoftButton(stringResource(R.string.sources), R.drawable.ic_globe, Modifier.fillMaxWidth()) { link(ctx, "https://github.com/joynix28/waveout-app/blob/main/docs/science.md") }
    }
}

private fun link(ctx: android.content.Context, url: String) { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

@Composable
private fun WidgetsPage(back: () -> Unit) {
    val ctx = LocalContext.current; val m = remember { AppWidgetManager.getInstance(ctx) }
    val info = remember { m.installedProviders.filter { it.provider.packageName == ctx.packageName }.associateBy { it.provider.className } }
    Page(stringResource(R.string.widgets), stringResource(R.string.widgets_how), back, stringResource(R.string.back)) {
        Block { Widgets.all.forEach { w -> val i = info[w.javaClass.name]; val pic = when (w.layout) { R.layout.w_water -> R.drawable.ic_drop; R.layout.w_dust -> R.drawable.ic_dust; R.layout.w_favourite -> R.drawable.ic_star; R.layout.w_timer -> R.drawable.ic_schedule; R.layout.w_programs -> R.drawable.ic_waves; R.layout.w_speakers -> R.drawable.ic_volume_up; R.layout.w_power -> R.drawable.ic_bolt; R.layout.w_duration -> R.drawable.ic_hourglass; R.layout.w_frequency -> R.drawable.ic_tune; R.layout.w_last -> R.drawable.ic_history; R.layout.w_week -> R.drawable.ic_report; R.layout.w_tip -> R.drawable.ic_info; R.layout.w_check -> R.drawable.ic_mic; R.layout.w_buzz -> R.drawable.ic_vibration; else -> R.drawable.ic_widgets }
            Line(pic, remember(i) { i?.loadLabel(ctx.packageManager).orEmpty() }, i?.let { if (Build.VERSION.SDK_INT >= 31) it.loadDescription(ctx)?.toString() else null }, { Icon(painterResource(R.drawable.ic_add), stringResource(R.string.add), Modifier.size(22.dp)) }) { if (m.isRequestPinAppWidgetSupported) m.requestPinAppWidget(ComponentName(ctx, w.javaClass), null, null) } } }
        Note(stringResource(R.string.tiles_how), R.drawable.ic_settings)
    }
}

@Composable
private fun LookPage(back: () -> Unit) {
    val ctx = LocalContext.current; val s = ctx.app.settings
    val look by s.look.flow.collectAsStateWithLifecycle(); val dynamic by s.dynamic.flow.collectAsStateWithLifecycle(); val hue by s.hue.flow.collectAsStateWithLifecycle(); val glass by s.glass.flow.collectAsStateWithLifecycle(); val motion by s.motion.flow.collectAsStateWithLifecycle()
    var tongue by remember { mutableStateOf(Languages.current(ctx)) }
    Page(stringResource(R.string.look), null, back, stringResource(R.string.back)) {
        Block(title = stringResource(R.string.theme)) { Chips(Look.entries, look, { stringResource(when (it) { Look.SYSTEM -> R.string.look_system; Look.LIGHT -> R.string.look_light; Look.DARK -> R.string.look_dark; Look.BLACK -> R.string.look_black }) }) { s.look.value = it } }
        Block(title = stringResource(R.string.colour)) {
            if (Build.VERSION.SDK_INT >= 31) Toggle(stringResource(R.string.dynamic), stringResource(R.string.dynamic_sub), dynamic) { s.dynamic.value = it }
            if (!dynamic || Build.VERSION.SDK_INT < 31) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { listOf(225f, 260f, 195f, 155f, 120f, 75f, 45f, 20f, 350f, 310f).forEach { h -> val name = stringResource(R.string.colour) + " ${h.toInt()}"; Box(Modifier.size(48.dp).clip(CircleShape).background(tone(0.62f, 0.14f, h)).border(if (hue == h) 4.dp else 0.dp, if (hue == h) MaterialTheme.colorScheme.onSurface else androidx.compose.ui.graphics.Color.Transparent, CircleShape).clickable(role = Role.RadioButton) { s.hue.value = h }.semantics { contentDescription = name }) } }
                Knob(stringResource(R.string.shade), "${hue.toInt()}°", hue, 0f..359f) { s.hue.value = it }
            }
        }
        Block { Toggle(stringResource(R.string.glass), stringResource(R.string.glass_sub), glass && Build.VERSION.SDK_INT >= 31, Build.VERSION.SDK_INT >= 31) { s.glass.value = it }; Toggle(stringResource(R.string.motion), stringResource(R.string.motion_sub), motion) { s.motion.value = it } }
        Block(title = stringResource(R.string.language)) { Tongues(tongue) { tongue = it } }
    }
}

@Composable
fun Tongues(at: String, onPick: (String) -> Unit) {
    val ctx = LocalContext.current; val system = stringResource(R.string.look_system)
    Chips(listOf("") + Languages.all, at, { if (it.isEmpty()) system else Locale.forLanguageTag(it).let { l -> l.getDisplayLanguage(l).replaceFirstChar(Char::titlecase) } }) { Languages.set(ctx, it); onPick(it); if (Build.VERSION.SDK_INT < 33) { var c: android.content.Context = ctx; while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext; (c as? android.app.Activity)?.recreate() }; Widgets.refresh(ctx.app) }
}

@Composable
private fun SessionPage(back: () -> Unit) {
    val s = LocalContext.current.app.settings; val chime by s.chime.flow.collectAsStateWithLifecycle(); val keep by s.keepOn.flow.collectAsStateWithLifecycle(); val swapped by s.swapped.flow.collectAsStateWithLifecycle()
    Page(stringResource(R.string.session), null, back, stringResource(R.string.back)) {
        Block { Toggle(stringResource(R.string.chime), stringResource(R.string.chime_sub), chime) { s.chime.value = it }; Toggle(stringResource(R.string.keep_on), stringResource(R.string.keep_on_sub), keep) { s.keepOn.value = it }; Toggle(stringResource(R.string.swapped), stringResource(R.string.swapped_sub), swapped) { s.swapped.value = it } }
        PowerBlock()
    }
}

@Composable
private fun ShizukuPage(back: () -> Unit) {
    val ctx = LocalContext.current; val s = ctx.app.settings; val power = ctx.app.power; val state by power.state.collectAsStateWithLifecycle()
    val on by s.power1.flow.collectAsStateWithLifecycle(); val buzz by s.forceBuzz.flow.collectAsStateWithLifecycle(); val quiet by s.quiet.flow.collectAsStateWithLifecycle(); val stereo by s.stereo.flow.collectAsStateWithLifecycle()
    var report by remember { mutableStateOf<String?>(null) }; var load by remember { mutableStateOf(0) }
    LaunchedEffect(load) { if (load > 0) report = withContext(Dispatchers.IO) { power.report() } }
    Page(stringResource(R.string.shizuku), stringResource(R.string.shizuku_what), back, stringResource(R.string.back)) {
        Block {
            Toggle(stringResource(R.string.shizuku_on), stringResource(when (state) { Power.State.MISSING -> R.string.sz_missing; Power.State.ASLEEP -> R.string.sz_asleep; Power.State.ASK -> R.string.sz_ask; Power.State.REFUSED -> R.string.sz_refused; Power.State.LINKING -> R.string.sz_linking; Power.State.READY -> R.string.sz_ready }), on) { power.turn(it) }
            if (state == Power.State.MISSING) SoftButton(stringResource(R.string.sz_get), R.drawable.ic_globe, Modifier.fillMaxWidth()) { link(ctx, "https://shizuku.rikka.app/") }
            if (state == Power.State.ASLEEP) SoftButton(stringResource(R.string.sz_open), R.drawable.ic_play_arrow, Modifier.fillMaxWidth()) { ctx.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")?.let { ctx.startActivity(it) } }
        }
        val ready = on && state == Power.State.READY
        Block { Toggle(stringResource(R.string.sz_buzz), stringResource(R.string.sz_buzz_sub), buzz, ready) { s.forceBuzz.value = it }; Toggle(stringResource(R.string.sz_quiet), stringResource(R.string.sz_quiet_sub), quiet, ready) { s.quiet.value = it }; Toggle(stringResource(R.string.sz_stereo), stringResource(R.string.sz_stereo_sub), stereo, ready) { s.stereo.value = it } }
        if (ready) { SoftButton(stringResource(R.string.sz_report), R.drawable.ic_visibility, Modifier.fillMaxWidth()) { load++ }; report?.let { Block { Text(it, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace) } } }
        Note(stringResource(R.string.sz_limits), R.drawable.ic_info)
    }
}

@Composable
private fun About(back: () -> Unit) {
    val ctx = LocalContext.current
    Page("WaveOut " + BuildConfig.VERSION_NAME, stringResource(R.string.about_sub), back, stringResource(R.string.back)) {
        Block { Row { Icon(painterResource(R.drawable.ic_lock), null, Modifier.size(24.dp)); Body(stringResource(R.string.privacy), Modifier.padding(start = 12.dp)) } }
        Block { Line(R.drawable.ic_download, stringResource(R.string.news), stringResource(R.string.news_sub)) { link(ctx, "https://github.com/joynix28/waveout-app/releases/latest") }; Line(R.drawable.ic_code, stringResource(R.string.source), "github.com/joynix28/waveout-app") { link(ctx, "https://github.com/joynix28/waveout-app") }; Line(R.drawable.ic_report, stringResource(R.string.problem), stringResource(R.string.problem_sub)) { link(ctx, "https://github.com/joynix28/waveout-app/issues/new") } }
        Block(title = stringResource(R.string.licences)) { Small("WaveOut — MIT, joynix28\nPhosphor Icons — MIT\nShizuku API — MIT, RikkaApps\nJetpack Compose, AndroidX, Kotlin — Apache 2.0") }
    }
}
