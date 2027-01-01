// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** La place prise par la barre, en bas ou sur le côté : le contenu passe dessous mais s'arrête avant. */
val LocalRoom = compositionLocalOf { PaddingValues(0.dp) }

/** Une page : un grand titre en haut, loin du pouce, et le contenu centré sur les grands écrans. */
@Composable
fun Page(title: String, sub: String? = null, back: (() -> Unit)? = null, backLabel: String = "", content: @Composable ColumnScope.() -> Unit) {
    val safe = WindowInsets.safeDrawing.asPaddingValues(); val room = LocalRoom.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(room).padding(top = safe.calculateTopPadding(), bottom = safe.calculateBottomPadding() + 24.dp).widthIn(max = 680.dp).fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (back != null) RoundButton(R_back, backLabel, Modifier.padding(top = 8.dp), onClick = back) else Spacer(Modifier.height(28.dp))
            Column(Modifier.padding(bottom = 6.dp)) {
                Text(title, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
                if (sub != null) Text(sub, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
            content()
        }
        // L'heure et la batterie restent lisibles quand le contenu passe dessous.
        val b = MaterialTheme.colorScheme.background
        Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(safe.calculateTopPadding() * 1.35f).background(Brush.verticalGradient(0f to b.copy(alpha = 0.96f), 0.7f to b.copy(alpha = 0.85f), 1f to b.copy(alpha = 0f))))
    }
}
private val R_back = io.github.joynix28.waveout.R.drawable.ic_arrow_back

/** Un bloc de contenu : opaque, coins larges. */
@Composable
fun Block(modifier: Modifier = Modifier, title: String? = null, color: Color = MaterialTheme.colorScheme.surfaceContainer, pad: Dp = 18.dp, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = color) {
        Column(Modifier.padding(pad), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (title != null) Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}

/** S'enfonce sous le doigt, et revient avec un petit rebond. */
@Composable
fun Modifier.press(source: MutableInteractionSource): Modifier {
    val down by source.collectIsPressedAsState(); val k by animateFloatAsState(if (down && LocalMotion.current) 0.94f else 1f, Springs.fast(), label = "press")
    return graphicsLayer { scaleX = k; scaleY = k }
}

@Composable
fun BigButton(text: String, icon: Int?, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary, on: Color = MaterialTheme.colorScheme.onPrimary, enabled: Boolean = true, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }; val haptic = LocalHapticFeedback.current
    Surface(onClick = { haptic.performHapticFeedback(HapticFeedbackType.Confirm); onClick() }, modifier = modifier.heightIn(min = 60.dp).press(src), enabled = enabled, shape = CircleShape, color = if (enabled) color else MaterialTheme.colorScheme.surfaceContainerHighest, contentColor = if (enabled) on else MaterialTheme.colorScheme.onSurfaceVariant, interactionSource = src) {
        Row(Modifier.padding(horizontal = 24.dp, vertical = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) { Icon(painterResource(icon), null, Modifier.size(24.dp)); Spacer(Modifier.width(10.dp)) }
            Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun SoftButton(text: String, icon: Int? = null, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) = BigButton(text, icon, modifier.heightIn(min = 52.dp), MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, enabled, onClick)

@Composable
fun RoundButton(icon: Int, label: String, modifier: Modifier = Modifier, size: Dp = 48.dp, color: Color = MaterialTheme.colorScheme.surfaceContainerHigh, on: Color = MaterialTheme.colorScheme.onSurface, enabled: Boolean = true, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    Surface(onClick = onClick, modifier = modifier.size(size).press(src).semantics { contentDescription = label }, enabled = enabled, shape = CircleShape, color = color, contentColor = on.copy(alpha = if (enabled) 1f else 0.4f), interactionSource = src) { Box(contentAlignment = Alignment.Center) { Icon(painterResource(icon), null, Modifier.size(size * 0.46f)) } }
}

/** Un choix parmi plusieurs, en pastilles qui défilent de côté. */
@Composable
fun <T> Chips(all: List<T>, picked: T?, label: @Composable (T) -> String, icon: (T) -> Int? = { null }, enabled: (T) -> Boolean = { true }, onPick: (T) -> Unit) {
    val haptic = LocalHapticFeedback.current
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        all.forEach { x ->
            val on = x == picked; val can = enabled(x); val c = MaterialTheme.colorScheme
            val back by animateColorAsState(if (on) c.primary else c.surfaceContainerHighest, Springs.fade(), label = "chip"); val ink by animateColorAsState(if (on) c.onPrimary else c.onSurface, Springs.fade(), label = "ink")
            val round by animateFloatAsState(if (on) 24f else 14f, Springs.move(), label = "round")
            Row(
                Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(round.coerceAtLeast(0f).dp)).background(back).selectable(on, enabled = can, role = Role.RadioButton) { haptic.performHapticFeedback(HapticFeedbackType.SegmentTick); onPick(x) }.graphicsLayer { alpha = if (can) 1f else 0.4f }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                icon(x)?.let { Icon(painterResource(it), null, Modifier.size(20.dp), tint = ink); Spacer(Modifier.width(8.dp)) }
                Text(label(x), style = MaterialTheme.typography.labelLarge, color = ink, maxLines = 1)
            }
        }
    }
}

/** Un réglage continu : son nom, sa valeur, et le curseur sur toute la largeur. */
@Composable
fun Knob(name: String, value: String, at: Float, range: ClosedFloatingPointRange<Float> = 0f..1f, steps: Int = 0, enabled: Boolean = true, onDone: () -> Unit = {}, onMove: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.primary)
        }
        Slider(at.coerceIn(range.start, range.endInclusive), onMove, Modifier.semantics { contentDescription = name; stateDescription = value }, enabled = enabled, valueRange = range, steps = steps, onValueChangeFinished = onDone)
    }
}

@Composable
fun Toggle(title: String, sub: String?, on: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val haptic = LocalHapticFeedback.current
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(MaterialTheme.shapes.small).toggleable(on, enabled = enabled, role = Role.Switch) { haptic.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff); onChange(it) }.graphicsLayer { alpha = if (enabled) 1f else 0.5f }, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) { Text(title, style = MaterialTheme.typography.titleSmall); if (sub != null) Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Switch(on, null, enabled = enabled)
    }
}

/** Une ligne qui mène ailleurs. */
@Composable
fun Line(icon: Int, title: String, sub: String? = null, end: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = Color.Transparent) { Row(Modifier.heightIn(min = 64.dp).padding(vertical = 6.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Badge(icon)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) { Text(title, style = MaterialTheme.typography.titleMedium); if (sub != null) Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis) }
        if (end != null) end() else Icon(painterResource(io.github.joynix28.waveout.R.drawable.ic_chevron_right), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    } }
}

@Composable
fun Badge(icon: Int, size: Dp = 44.dp, color: Color = MaterialTheme.colorScheme.primaryContainer, on: Color = MaterialTheme.colorScheme.onPrimaryContainer) =
    Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.36f)).background(color), contentAlignment = Alignment.Center) { Icon(painterResource(icon), null, Modifier.size(size * 0.5f), tint = on) }

@Composable
fun Note(text: String, icon: Int, warn: Boolean = false) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(if (warn) c.errorContainer else c.tertiaryContainer).padding(14.dp), verticalAlignment = Alignment.Top) {
        Icon(painterResource(icon), null, Modifier.size(22.dp), tint = if (warn) c.onErrorContainer else c.onTertiaryContainer)
        Text(text, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyMedium, color = if (warn) c.onErrorContainer else c.onTertiaryContainer)
    }
}

@Composable fun Body(text: String, modifier: Modifier = Modifier) = Text(text, modifier, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
@Composable fun Small(text: String, modifier: Modifier = Modifier, strong: Boolean = false) = Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = if (strong) FontWeight.SemiBold else null)
