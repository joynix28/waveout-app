// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.joynix28.waveout.R
import kotlin.math.abs
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class Tab(val name: Int, val icon: Int)
val tabs = listOf(Tab(R.string.tab_clean, R.drawable.ic_drop), Tab(R.string.tab_programs, R.drawable.ic_waves), Tab(R.string.tab_lab, R.drawable.ic_tune), Tab(R.string.tab_check, R.drawable.ic_mic), Tab(R.string.tab_more, R.drawable.ic_settings))

/**
 * La barre de verre. Une goutte d'eau y marque la page : elle suit le doigt, s'étire quand il va vite, et se reforme quand il s'arrête.
 * On la tire, on touche une page, ou l'on balaie l'écran : c'est la même position, celle du défilement des pages.
 */
@Composable
fun DropBar(pager: PagerState, glass: Glass, tall: Boolean, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme; val scope = rememberCoroutineScope(); val haptic = LocalHapticFeedback.current; val motion = LocalMotion.current
    val length = remember { mutableIntStateOf(1) }; val tail = remember { Animatable(pager.currentPage.toFloat()) }
    LaunchedEffect(pager, motion) { snapshotFlow { pager.currentPage + pager.currentPageOffsetFraction }.collectLatest { if (motion) tail.animateTo(it, androidx.compose.animation.core.spring(0.55f, 260f)) else tail.snapTo(it) } }
    LaunchedEffect(pager) { var first = true; snapshotFlow { pager.currentPage }.collect { if (!first) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick); first = false } }
    val drag = rememberDraggableState { d -> pager.dispatchRawDelta(d * tabs.size / length.intValue * pager.layoutInfo.pageSize) }
    Box(
        modifier.glass(glass, 34.dp, c.surfaceContainer.copy(alpha = if (LocalDark.current) 0.66f else 0.74f), c.surfaceContainerHigh)
            .onSizeChanged { length.intValue = (if (tall) it.height else it.width).coerceAtLeast(1) }
            .draggable(drag, if (tall) Orientation.Vertical else Orientation.Horizontal, onDragStopped = { v ->
                val at = pager.currentPage + pager.currentPageOffsetFraction + v / length.intValue * tabs.size * 0.12f
                scope.launch { pager.animateScrollToPage(Math.round(at).coerceIn(0, tabs.lastIndex), animationSpec = Springs.move()) }
            }),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val along = if (tall) size.height else size.width; val across = if (tall) size.width else size.height; val cell = along / tabs.size
            val head = (pager.currentPage + pager.currentPageOffsetFraction + 0.5f) * cell; val back = (tail.value + 0.5f) * cell
            val stretch = (abs(head - back) / cell).coerceIn(0f, 1.6f)
            val long = (cell * 0.46f).coerceAtMost(36.dp.toPx()); val thick = across * 0.40f
            val p = blob(head, back, long, thick, stretch, across / 2, tall)
            drawPath(p, Brush.linearGradient(listOf(c.primary.copy(alpha = 0.30f), c.primary.copy(alpha = 0.52f)), Offset.Zero, if (tall) Offset(size.width, 0f) else Offset(0f, size.height)))
            drawPath(p, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.05f), c.primary.copy(alpha = 0.5f)), Offset.Zero, if (tall) Offset(size.width, 0f) else Offset(0f, size.height)), style = Stroke(1.4.dp.toPx()))
        }
        // Cinq noms côte à côte : au-delà d'un certain grossissement ils seraient coupés, l'icône et TalkBack prennent le relais.
        val small = (LocalDensity.current.fontScale / 1.15f).coerceAtLeast(1f)
        val items: @Composable (Modifier) -> Unit = { m ->
            tabs.forEachIndexed { i, tab ->
                Column(
                    m.selectable(pager.targetPage == i, interactionSource = null, indication = null, role = Role.Tab) { scope.launch { if (motion) pager.animateScrollToPage(i, animationSpec = Springs.move()) else pager.scrollToPage(i) } }
                        .graphicsLayer { val near = (1 - abs(pager.currentPage + pager.currentPageOffsetFraction - i)).coerceIn(0f, 1f); val k = 1 + 0.08f * near; scaleX = k; scaleY = k; alpha = 0.78f + 0.22f * near },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Icon(painterResource(tab.icon), null, Modifier.size(24.dp), tint = c.onSurface)
                    Text(stringResource(tab.name), style = MaterialTheme.typography.labelSmall.let { it.copy(fontSize = it.fontSize / small, lineHeight = it.lineHeight / small) }, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp, start = 2.dp, end = 2.dp))
                }
            }
        }
        if (tall) Column(Modifier.width(84.dp).fillMaxHeight().selectableGroup()) { items(Modifier.weight(1f).fillMaxWidth()) }
        else Row(Modifier.fillMaxWidth().height(68.dp).selectableGroup()) { items(Modifier.weight(1f).fillMaxHeight()) }
    }
}

/** Une goutte entre sa tête et sa queue : un ovale au repos, qui se pince vers l'arrière quand elle file. */
private fun blob(head: Float, back: Float, long: Float, thick: Float, stretch: Float, mid: Float, tall: Boolean): Path {
    val sign = if (head >= back) 1f else -1f
    val a = thick * (1 - 0.14f * stretch); val b = thick * (1 - 0.48f * stretch.coerceAtMost(1.4f) / 1.4f - 0.1f * stretch.coerceAtMost(1f))
    val front = head + long * sign; val rear = back - long * (1 - 0.35f * stretch.coerceAtMost(1f)) * sign
    val p = Path(); val k = 0.55f
    fun o(x: Float, y: Float) = if (tall) Offset(mid + y, x) else Offset(x, mid + y)
    fun to(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) { val q = o(x1, y1); val r = o(x2, y2); val s = o(x3, y3); p.cubicTo(q.x, q.y, r.x, r.y, s.x, s.y) }
    o(front, 0f).let { p.moveTo(it.x, it.y) }
    val body = head - (long * 0.15f) * sign; val waist = back + (long * 0.15f) * sign
    to(front, a * k * 1.5f, head + long * 0.7f * sign, a, body, a)
    to((body + waist) / 2, a, (body + waist) / 2, b, waist, b)
    to(back - long * 0.55f * sign, b, rear, b * k * 1.5f, rear, 0f)
    to(rear, -b * k * 1.5f, back - long * 0.55f * sign, -b, waist, -b)
    to((body + waist) / 2, -b, (body + waist) / 2, -a, body, -a)
    to(head + long * 0.7f * sign, -a, front, -a * k * 1.5f, front, 0f)
    p.close(); return p
}
