// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.joynix28.waveout.sound.Program
import io.github.joynix28.waveout.sound.Target
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.tan

/** Le temps qui passe, en secondes, image par image ; arrêté quand les animations sont coupées. Lu au moment de dessiner, il ne recompose rien. */
@Composable
fun rememberClock(on: Boolean = true): FloatState {
    val t = remember { mutableFloatStateOf(0f) }; val run = on && LocalMotion.current
    LaunchedEffect(run) { if (run) { var last = withFrameNanos { it }; while (true) withFrameNanos { t.floatValue += ((it - last) / 1e9f).coerceAtMost(0.05f); last = it } } }
    return t
}

/** L'inclinaison du téléphone, en radians : l'eau reste à plat quand on le penche. */
@Composable
fun rememberTilt(): FloatState {
    val ctx = LocalContext.current; val tilt = remember { mutableFloatStateOf(0f) }; val on = LocalMotion.current
    LifecycleResumeEffect(on) {
        val m = ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) { val x = e.values[0]; val y = e.values[1]; val a = if (abs(x) + abs(y) < 2f) 0f else atan2(x, abs(y).coerceAtLeast(0.5f)).coerceIn(-0.7f, 0.7f); tilt.floatValue += (a - tilt.floatValue) * 0.12f }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (on) m?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { m.registerListener(l, it, SensorManager.SENSOR_DELAY_UI) }
        onPauseOrDispose { m?.unregisterListener(l) }
    }
    return tilt
}

fun dropPath(w: Float, h: Float): Path = Path().apply {
    moveTo(w * 0.5f, 0f)
    cubicTo(w * 0.60f, h * 0.17f, w, h * 0.42f, w, h * 0.64f)
    cubicTo(w, h * 0.85f, w * 0.78f, h, w * 0.5f, h)
    cubicTo(w * 0.22f, h, 0f, h * 0.85f, 0f, h * 0.64f)
    cubicTo(0f, h * 0.42f, w * 0.40f, h * 0.17f, w * 0.5f, 0f)
    close()
}

/**
 * La goutte : un verre en forme de goutte, avec de l'eau dedans. Elle se vide pendant la séance, et des gouttelettes en tombent.
 * @param level de 0 (vide) à 1
 */
@Composable
fun WaterDrop(modifier: Modifier, level: () -> Float, running: Boolean, force: () -> Float) {
    val clock = rememberClock(); val tilt = rememberTilt(); val c = MaterialTheme.colorScheme; val dark = LocalDark.current
    val deep = c.primary; val light = lerp(c.primary, if (dark) Color.Black else Color.White, 0.35f); val wall = c.primaryContainer
    Canvas(modifier.aspectRatio(0.84f)) {
        val t = clock.floatValue; val h = size.height * 0.86f; val w = size.width.coerceAtMost(h * 0.8f); val left = (size.width - w) / 2
        val shape = dropPath(w, h); shape.translate(Offset(left, 0f))
        val shake = if (running) sin(t * 40) * 1.6f * force() * density else 0f
        drawContext.transform.translate(shake, 0f)
        drawPath(shape, Brush.verticalGradient(listOf(wall.copy(alpha = 0.55f), wall)))
        val top = h * (1f - 0.80f * level().coerceIn(0f, 1f)); val slope = tan(tilt.floatValue)
        clipPath(shape) {
            for (layer in 0..1) {
                val wave = Path(); val amp = h * (if (running) 0.022f + 0.02f * force() else 0.014f) * (1.4f - layer * 0.5f); val speed = (if (running) 4.2f else 1.5f) + layer
                var x = 0f; wave.moveTo(0f, size.height)
                while (x <= size.width + 8) { wave.lineTo(x, top + slope * (x - size.width / 2) + amp * sin(x / size.width * 2 * PI.toFloat() * (1.3f + layer * 0.5f) + t * speed * (if (layer == 0) 1 else -1))); x += 8f }
                wave.lineTo(size.width, size.height); wave.close()
                drawPath(wave, if (layer == 0) Brush.verticalGradient(listOf(light.copy(alpha = 0.6f), deep.copy(alpha = 0.6f)), startY = top, endY = h) else Brush.verticalGradient(listOf(light, deep), startY = top, endY = h))
            }
            // Des bulles, plus vives quand le son joue.
            for (i in 0 until 9) { val p = ((t * (if (running) 0.55f else 0.16f) * (0.6f + i * 0.07f) + i * 0.37f) % 1f); val y = h - (h - top) * p; val x = left + w * (0.2f + 0.6f * ((i * 0.618f) % 1f)) + sin(t * 2 + i) * 6f; drawCircle(Color.White.copy(alpha = 0.30f * (1 - p)), (3f + i % 4 * 1.8f) * density / 2, Offset(x, y)) }
        }
        // Le reflet du verre.
        drawPath(shape, Brush.linearGradient(listOf(Color.White.copy(alpha = if (dark) 0.35f else 0.9f), Color.Transparent, deep.copy(alpha = 0.35f)), Offset(left, 0f), Offset(left + w, h)), style = Stroke(2.2f * density))
        drawArc(Color.White.copy(alpha = if (dark) 0.22f else 0.5f), 150f, 48f, false, Offset(left + w * 0.11f, h * 0.38f), Size(w * 0.78f, h * 0.54f), style = Stroke(5f * density, cap = StrokeCap.Round))
        if (running) for (i in 0 until 6) { val p = ((t * 0.9f + i * 0.29f) % 1f); val x = size.width / 2 + w * 0.5f * (((i * 0.618f) % 1f) - 0.5f); val r = (2.2f + i % 3) * density * (1 - p * 0.5f); drawOval(deep.copy(alpha = (1 - p) * force().coerceAtLeast(0.2f)), Offset(x - r, h * 0.985f + p * p * (size.height - h)), Size(r * 2, r * 2.6f)) }
        drawContext.transform.translate(-shake, 0f)
    }
}

/** L'onde telle qu'elle sort : plus serrée dans les aigus, plus haute quand c'est fort. */
@Composable
fun WaveLine(modifier: Modifier, hz: () -> Float, force: () -> Float) {
    val clock = rememberClock(); val c = MaterialTheme.colorScheme
    Canvas(modifier.fillMaxWidth().height(72.dp).clipToBounds()) {
        val mid = size.height / 2; val turns = if (hz() <= 0) 1f else (1.5f + ln(hz().coerceAtLeast(20f) / 20f) * 2.2f); val a = mid * 0.86f * (if (hz() <= 0) 0.02f else 0.18f + 0.82f * force())
        for (k in 2 downTo 0) {
            val p = Path(); var x = 0f
            while (x <= size.width) { val u = x / size.width; val env = sin(u * PI.toFloat()); val y = mid + a * env * (1 - k * 0.28f) * sin(u * turns * 2 * PI.toFloat() - clock.floatValue * (5f + k)); if (x == 0f) p.moveTo(x, y) else p.lineTo(x, y); x += 3f }
            drawPath(p, (if (k == 0) c.primary else if (k == 1) c.tertiary else c.secondary).copy(alpha = 1f - k * 0.35f), style = Stroke((3.4f - k * 0.8f) * density, cap = StrokeCap.Round))
        }
    }
}

/** Le chemin d'un programme dans le temps : en haut les aigus, en bas les graves. @param at où l'on en est, de 0 à 1 ; négatif : nulle part */
@Composable
fun ProgramCurve(p: Program, modifier: Modifier, at: () -> Float = { -1f }) {
    val c = MaterialTheme.colorScheme
    Canvas(modifier.fillMaxWidth().height(96.dp)) {
        fun y(hz: Double) = (size.height * (1 - ln(hz / 60) / ln(14000.0 / 60))).toFloat().coerceIn(3f, size.height - 3f)
        for (g in listOf(100.0, 1000.0, 10000.0)) drawLine(c.outlineVariant.copy(alpha = 0.6f), Offset(0f, y(g)), Offset(size.width, y(g)), 1f)
        val total = p.cycle; var from = 0.0
        p.steps.forEach { s ->
            if (s.level > 0) {
                val x0 = (from / total * size.width).toFloat(); val w = (s.seconds / total * size.width).toFloat(); var x = 0f; var last: Offset? = null
                while (x <= w) {
                    val t = x / w * s.seconds; val o = Offset(x0 + x, y(s.hzAt(t)))
                    // Un son coupé se dessine en pointillés, serrés comme ses coupures.
                    val on = s.pulse <= 0 || (x / (40f / s.pulse.toFloat().coerceAtMost(12f) * density)) % 1f < s.duty
                    last?.let { if (on) drawLine(c.primary.copy(alpha = (0.35f + 0.65f * s.level).toFloat()), it, o, 4f * density, StrokeCap.Round) }
                    last = o; x += 2.5f
                }
            }
            from += s.seconds
        }
        if (at() >= 0) drawLine(c.tertiary, Offset(at() * size.width, 0f), Offset(at() * size.width, size.height), 2f * density)
    }
}

/** Le téléphone dessiné, avec ses sorties qui s'allument. On touche le haut, le milieu ou le bas pour choisir. */
@Composable
fun PhoneSketch(target: Target, running: Boolean, modifier: Modifier, onPick: (Target) -> Unit) {
    val clock = rememberClock(); val c = MaterialTheme.colorScheme; val pick by rememberUpdatedState(onPick)
    Canvas(modifier.aspectRatio(0.56f).pointerInput(Unit) { detectTapGestures { o -> pick(if (o.y < size.height * 0.33f) Target.TOP else if (o.y > size.height * 0.67f) Target.BOTTOM else Target.ALL) } }) {
        val pad = 14f * density; val body = Size(size.width - pad * 2, size.height - pad * 2); val r = 22f * density; val t = clock.floatValue
        val slow = (sin(t * PI.toFloat() / 1.5f - PI.toFloat() / 2) + 1) / 2
        val up = when (target) { Target.TOP, Target.EARPIECE, Target.ALL, Target.EVERYWHERE -> 1f; Target.ALTERNATE -> 1 - slow; Target.BOTTOM -> 0f }
        val down = when (target) { Target.BOTTOM, Target.ALL, Target.EVERYWHERE -> 1f; Target.ALTERNATE -> slow; else -> 0f }
        fun rings(y: Float, k: Float, dir: Int) { if (k <= 0.02f) return; for (i in 0..2) { val p = if (running) ((t * 1.4f + i / 3f) % 1f) else (i + 1) / 3.4f; drawArc(c.primary.copy(alpha = (1 - p) * 0.75f * k), if (dir < 0) 205f else 25f, 130f, false, Offset(size.width / 2 - size.width * 0.45f * p, y - size.width * 0.28f * p), Size(size.width * 0.9f * p, size.width * 0.56f * p), style = Stroke(3f * density, cap = StrokeCap.Round)) } }
        rings(pad + 6 * density, up, -1); rings(size.height - pad - 6 * density, down, 1)
        drawRoundRect(c.surfaceContainerHighest, Offset(pad, pad), body, CornerRadius(r)); drawRoundRect(c.outline, Offset(pad, pad), body, CornerRadius(r), style = Stroke(2.5f * density))
        drawRoundRect(c.surface, Offset(pad + 6 * density, pad + 6 * density), Size(body.width - 12 * density, body.height - 12 * density), CornerRadius(r - 5 * density))
        drawRoundRect(androidx.compose.ui.graphics.lerp(c.outlineVariant, c.primary, up), Offset(size.width / 2 - 15 * density, pad + 12 * density), Size(30 * density, 5 * density), CornerRadius(3 * density))
        for (i in -2..2) drawCircle(androidx.compose.ui.graphics.lerp(c.outlineVariant, c.primary, down), 2.6f * density, Offset(size.width / 2 + i * 8 * density, size.height - pad - 14 * density))
    }
}
