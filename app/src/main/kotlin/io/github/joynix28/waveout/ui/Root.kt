// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.ui

import android.animation.ValueAnimator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.joynix28.waveout.R
import io.github.joynix28.waveout.app
import io.github.joynix28.waveout.session.Now
import io.github.joynix28.waveout.session.Phase
import io.github.joynix28.waveout.session.Session
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun Root(asked: MutableState<Int>) {
    val s = LocalContext.current.app.settings
    val welcomed by s.welcomed.flow.collectAsStateWithLifecycle(); val wanted by s.motion.flow.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalMotion provides (wanted && ValueAnimator.areAnimatorsEnabled())) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (!welcomed) Welcome { s.welcomed.value = true } else Main(asked)
        }
    }
}

@Composable
private fun Main(asked: MutableState<Int>) {
    val s = LocalContext.current.app.settings; val scope = rememberCoroutineScope()
    val pager = rememberPagerState { tabs.size }
    val now by Session.calm.collectAsStateWithLifecycle(Session.now.value)
    val playing = now.phase != Phase.IDLE
    /** Le grand écran de la séance peut être réduit ; la fin d'une séance l'affiche jusqu'à ce qu'on le ferme. */
    var small by rememberSaveable { mutableStateOf(false) }; var ended by remember { mutableStateOf<Now?>(null) }
    LaunchedEffect(playing) { if (playing) { ended = null; if (!now.quiet) small = false } else if (now.end != null && !now.quiet && !small) ended = now }
    LaunchedEffect(asked.value) { if (asked.value >= 0) { pager.scrollToPage(asked.value); small = true; asked.value = -1 } }
    val glassOn by s.glass.flow.collectAsStateWithLifecycle(); val glass = rememberGlass(glassOn)
    BackHandler(pager.currentPage != 0) { scope.launch { pager.animateScrollToPage(0, animationSpec = Springs.move()) } }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val tall = maxWidth >= 600.dp
        val room = if (tall) PaddingValues(start = 108.dp) else PaddingValues(bottom = if (playing && !now.quiet) 168.dp else 96.dp)
        Box(Modifier.fillMaxSize().behindGlass(glass).background(MaterialTheme.colorScheme.background)) {
            CompositionLocalProvider(LocalRoom provides room) {
                HorizontalPager(pager, Modifier.fillMaxSize(), key = { it }) { i ->
                    Box(Modifier.fillMaxSize().graphicsLayer { val d = abs(pager.currentPage - i + pager.currentPageOffsetFraction).coerceIn(0f, 1f); alpha = 1 - d * 0.5f; val k = 1 - d * 0.06f; scaleX = k; scaleY = k }) {
                        when (i) { 0 -> Clean(); 1 -> ProgramsPage(); 2 -> LabPage(); 3 -> CheckPage(); else -> MorePage(pager.currentPage == 4) }
                    }
                }
            }
        }
        Column(Modifier.align(if (tall) Alignment.CenterStart else Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp).widthIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!tall) Mini(playing && small && !now.quiet, glass) { small = false }
            DropBar(pager, glass, tall, if (tall) Modifier.heightIn(max = 460.dp).fillMaxHeight(0.96f) else Modifier.fillMaxWidth())
        }
        if (tall) Box(Modifier.align(Alignment.BottomEnd).windowInsetsPadding(WindowInsets.safeDrawing).padding(20.dp).widthIn(max = 380.dp)) { Mini(playing && small && !now.quiet, glass) { small = false } }
        val shown = playing && !now.quiet && !small
        AnimatedVisibility(shown || ended != null, enter = fadeIn(Springs.fade()) + scaleIn(Springs.move(), 0.92f), exit = fadeOut(Springs.fade()) + scaleOut(Springs.move(), 0.96f)) {
            BackHandler { if (playing) small = true else ended = null }
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                val e = ended
                if (e != null && !playing) Done(e) { ended = null } else Playing { small = true }
            }
        }
    }
}

/** La séance, réduite au-dessus de la barre. */
@Composable
private fun Mini(shown: Boolean, glass: Glass, onOpen: () -> Unit) {
    val c = MaterialTheme.colorScheme
    AnimatedVisibility(shown, enter = slideInVertically(Springs.move()) { it } + fadeIn(), exit = slideOutVertically(Springs.move()) { it } + fadeOut()) {
        val now by Session.now.collectAsStateWithLifecycle()
        Row(Modifier.fillMaxWidth().glass(glass, 28.dp, c.primaryContainer.copy(alpha = 0.7f), c.primaryContainer).clickable(role = Role.Button, onClick = onOpen).heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(now.program?.name().orEmpty(), style = MaterialTheme.typography.titleSmall, color = c.onPrimaryContainer, maxLines = 1)
                Text(if (now.total > 0) clockText(now.left) else clockText(now.elapsed), style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = c.onPrimaryContainer)
            }
            RoundButton(if (now.phase == Phase.PAUSED) R.drawable.ic_play_arrow else R.drawable.ic_pause, stringResource(if (now.phase == Phase.PAUSED) R.string.resume else R.string.pause)) { Session.pause() }
            RoundButton(R.drawable.ic_close, stringResource(R.string.stop), Modifier.padding(start = 8.dp)) { Session.stop() }
        }
    }
}
