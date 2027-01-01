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
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.joynix28.waveout.Languages
import io.github.joynix28.waveout.session.Phase
import io.github.joynix28.waveout.session.Session
import io.github.joynix28.waveout.sound.Buzz
import io.github.joynix28.waveout.sound.Kind
import io.github.joynix28.waveout.sound.Part
import io.github.joynix28.waveout.sound.Program
import io.github.joynix28.waveout.sound.Step
import io.github.joynix28.waveout.sound.Target
import kotlin.math.abs
import kotlinx.coroutines.launch

/** Le didacticiel : six pages où l'on essaie, plutôt que de lire. Il se revoit à tout moment depuis « Plus ». */
@Composable
fun Welcome(onDone: () -> Unit) {
    val ctx = LocalContext.current; val s = ctx.app.settings; val pager = rememberPagerState { 6 }; val scope = rememberCoroutineScope(); val c = MaterialTheme.colorScheme
    val now by Session.calm.collectAsStateWithLifecycle(Session.now.value); val playing = now.phase != Phase.IDLE
    fun go(i: Int) { if (playing) Session.stop(); scope.launch { pager.animateScrollToPage(i, animationSpec = Springs.move()) } }
    BackHandler(pager.currentPage > 0) { go(pager.currentPage - 1) }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) { Spacer(Modifier.weight(1f)); TextButton({ if (playing) Session.stop(); onDone() }) { Text(stringResource(R.string.skip)) } }
        HorizontalPager(pager, Modifier.weight(1f)) { i ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
                @Composable fun head(t: Int, b: Int) { Text(stringResource(t), style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() }); Text(stringResource(b), style = MaterialTheme.typography.bodyLarge, color = c.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 460.dp)) }
                when (i) {
                    0 -> { WaterDrop(Modifier.height(260.dp), { 0.72f }, false, { 0f }); head(R.string.t1, R.string.t1b); var tongue by remember { mutableStateOf(Languages.current(ctx)) }; Tongues(tongue) { tongue = it } }
                    1 -> { PhoneSketch(Target.BOTTOM, true, Modifier.height(270.dp)) {}; head(R.string.t2, R.string.t2b) }
                    2 -> {
                        var side by remember { mutableStateOf(Target.BOTTOM) }; var heard by remember { mutableStateOf(false) }
                        PhoneSketch(side, playing, Modifier.height(230.dp)) { if (it != Target.ALL) side = it }; head(R.string.t3, R.string.t3b)
                        if (!heard) BigButton(stringResource(R.string.listen), R.drawable.ic_volume_up, Modifier.fillMaxWidth()) { side = Target.BOTTOM; s.swapped.value = false; Session.startLoose(ctx, Program("test-side", Kind.OWN, listOf(Step(Part.TONE, 1.0, 660.0, pulse = 3.0)), 4, Target.BOTTOM, Buzz.OFF), 4); heard = true }
                        else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { SoftButton(stringResource(R.string.heard_top), R.drawable.ic_up, Modifier.weight(1f)) { s.swapped.value = true; go(3) }; SoftButton(stringResource(R.string.heard_bottom), R.drawable.ic_down, Modifier.weight(1f)) { s.swapped.value = false; go(3) } }
                    }
                    3 -> {
                        val power by s.power.flow.collectAsStateWithLifecycle(); val mine = playing && now.program?.id == "test-try"
                        WaterDrop(Modifier.height(210.dp), { 0.6f }, mine, { power }); head(R.string.t4, R.string.t4b)
                        Block { Knob(stringResource(R.string.power), percent(power), power) { Session.power(ctx, it) } }
                        SoftButton(stringResource(if (mine) R.string.stop else R.string.try_it), if (mine) R.drawable.ic_close else R.drawable.ic_play_arrow, Modifier.fillMaxWidth()) { if (mine) Session.stop() else Session.startLoose(ctx, Program("test-try", Kind.OWN, listOf(Step(Part.PUSH, 4.0, 165.0, pulse = 3.5), Step(Part.LOOSEN, 4.0, 150.0, 700.0, 4.0)), 8, s.target.value, Buzz.STRONG), 8) }
                    }
                    4 -> { val b = rememberClock(); Canvas(Modifier.size(260.dp, 150.dp)) { drawBar(c.surfaceContainerHigh, c.primary, b.floatValue) }; head(R.string.t5, R.string.t5b) }
                    else -> { Badge(R.drawable.ic_shield, 110.dp); head(R.string.t6, R.string.t6b); Note(stringResource(R.string.warn_ears), R.drawable.ic_warning, true) }
                }
            }
        }
        Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { repeat(6) { i -> Canvas(Modifier.size(if (i == pager.currentPage) 26.dp else 10.dp, 10.dp)) { drawRoundRect(if (i == pager.currentPage) c.primary else c.outlineVariant, cornerRadius = CornerRadius(size.height / 2)) } } }
        BigButton(stringResource(if (pager.currentPage == 5) R.string.lets_go else R.string.next), if (pager.currentPage == 5) R.drawable.ic_check else null, Modifier.padding(horizontal = 24.dp, vertical = 12.dp).widthIn(max = 480.dp).fillMaxWidth()) { if (pager.currentPage == 5) { if (playing) Session.stop(); onDone() } else go(pager.currentPage + 1) }
    }
}

/** La barre en petit, avec sa goutte qui passe d'une page à l'autre. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBar(back: androidx.compose.ui.graphics.Color, ink: androidx.compose.ui.graphics.Color, t: Float) {
    val h = 64.dp.toPx(); val y = (size.height - h) / 2; drawRoundRect(back, Offset(0f, y), Size(size.width, h), CornerRadius(h / 2))
    val u = (t * 0.5f) % 2f; val tri = if (u < 1) u else 2 - u; val e = tri * tri * (3 - 2 * tri); val speed = 1 - abs(tri * 2 - 1); val cell = size.width / 5; val x = cell / 2 + e * cell * 4; val w = cell * (0.62f + 0.5f * speed); val k = h * (0.62f - 0.16f * speed)
    for (i in 0..4) drawCircle(ink.copy(alpha = 0.45f), 5.dp.toPx(), Offset(cell * (i + 0.5f), size.height / 2))
    drawOval(ink.copy(alpha = 0.55f), Offset(x - w / 2, size.height / 2 - k / 2), Size(w, k))
}
