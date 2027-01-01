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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.joynix28.waveout.sound.Kind
import io.github.joynix28.waveout.sound.Program
import io.github.joynix28.waveout.sound.Programs
import io.github.joynix28.waveout.widget.Widgets

/** Tous les programmes, rangés par usage. Une carte s'ouvre pour montrer son chemin dans les fréquences et dire pourquoi. */
@Composable
fun ProgramsPage() {
    val ctx = LocalContext.current; val own by ctx.app.store.own.collectAsStateWithLifecycle(); val start = rememberStart()
    var open by rememberSaveable { mutableStateOf("") }; var kind by rememberSaveable { mutableStateOf<Kind?>(null) }
    Page(stringResource(R.string.tab_programs), stringResource(R.string.programs_sub, Programs.all.size)) {
        Chips(listOf<Kind?>(null) + Kind.entries.filter { it != Kind.OWN || own.isNotEmpty() }, kind, { if (it == null) stringResource(R.string.every) else stringResource(it.label) }) { kind = it }
        Kind.entries.sortedBy { if (it == Kind.OWN) -1 else it.ordinal }.filter { kind == null || it == kind }.forEach { k ->
            val list = if (k == Kind.OWN) own else Programs.all.filter { it.kind == k }
            if (list.isNotEmpty()) {
                Text(stringResource(k.label), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 10.dp, start = 4.dp))
                list.forEach { p -> ProgramCard(p, open == p.id, { open = if (open == p.id) "" else p.id }) { start(p.id, null) } }
            }
        }
    }
}

@Composable
private fun ProgramCard(p: Program, open: Boolean, onOpen: () -> Unit, onStart: () -> Unit) {
    val ctx = LocalContext.current; val s = ctx.app.settings; val picked by s.program.flow.collectAsStateWithLifecycle(); val c = MaterialTheme.colorScheme
    Surface(onClick = onOpen, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = if (open) c.surfaceContainerHigh else c.surfaceContainer) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Badge(p.icon)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(p.name(), style = MaterialTheme.typography.titleMedium)
                    Small(clockText(p.seconds.toFloat()) + if (p.silent) "" else " · " + if (p.low == p.high) hzText(p.low.toFloat()) else hzText(p.low.toFloat()) + " – " + hzText(p.high.toFloat()))
                }
                RoundButton(R.drawable.ic_play_arrow, stringResource(R.string.start) + " " + p.name(), color = c.primary, on = c.onPrimary, onClick = onStart)
            }
            AnimatedVisibility(open) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Body(stringResource(p.about))
                    if (!p.silent) ProgramCurve(p, Modifier)
                    p.steps.filter { it.level > 0 }.forEach { st ->
                        Row(Modifier.fillMaxWidth()) {
                            Small(stringResource(st.part.label), Modifier.weight(1f), true)
                            Small((if (st.from == st.to) hzText(st.from.toFloat()) else hzText(st.from.toFloat()) + " → " + hzText(st.to.toFloat())) + (if (st.pulse > 0) " · " + stringResource(R.string.per_second, st.pulse.toString().removeSuffix(".0")) else ""))
                        }
                    }
                    SoftButton(stringResource(if (picked == p.id) R.string.is_favourite else R.string.make_favourite), if (picked == p.id) R.drawable.ic_star_fill else R.drawable.ic_star, Modifier.fillMaxWidth()) { s.program.value = p.id; s.seconds.value = p.seconds; Widgets.refresh(ctx.app) }
                    if (p.kind == Kind.OWN) TextButton({ ctx.app.store.delete(p.id) }) { Text(stringResource(R.string.delete), color = c.error) }
                }
            }
        }
    }
}
