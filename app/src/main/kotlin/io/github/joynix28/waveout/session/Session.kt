// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.session

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import io.github.joynix28.waveout.app
import io.github.joynix28.waveout.sound.Control
import io.github.joynix28.waveout.sound.End
import io.github.joynix28.waveout.sound.Part
import io.github.joynix28.waveout.sound.Program
import io.github.joynix28.waveout.sound.Step
import io.github.joynix28.waveout.sound.Target
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

enum class Phase { IDLE, RUNNING, PAUSED }

/** Ce qui joue en ce moment. @param total en secondes ; 0 : sans fin. @param quiet lancé du labo ou d'un essai : pas de grand écran, pas de ligne au journal */
data class Now(
    val phase: Phase = Phase.IDLE, val program: Program? = null, val elapsed: Float = 0f, val total: Float = 0f, val hz: Float = 0f,
    val part: Part = Part.TONE, val target: Target = Target.ALL, val outputs: List<Int> = emptyList(), val quiet: Boolean = false, val end: End? = null,
) {
    val left: Float get() = (total - elapsed).coerceAtLeast(0f)
    val progress: Float get() = if (total > 0) (elapsed / total).coerceIn(0f, 1f) else 0f
}

/** Une seule séance à la fois, la même pour l'application, les widgets, la notification et les réglages rapides. */
object Session {
    internal val state = MutableStateFlow(Now())
    val now: StateFlow<Now> = state
    /** La même séance sans ce qui bouge vingt fois par seconde : de quoi mettre un écran en page sans le refaire sans cesse. */
    val calm: Flow<Now> = state.map { it.copy(elapsed = 0f, hz = 0f, part = Part.TONE, outputs = emptyList()) }.distinctUntilChanged()
    val control = Control()
    /** Un programme d'un instant (labo, essai), qui n'est gardé nulle part. */
    @Volatile internal var loose: Program? = null

    fun start(ctx: Context, program: String? = null, seconds: Int? = null, target: Target? = null) = ContextCompat.startForegroundService(ctx, intent(ctx, program, seconds, target))

    fun intent(ctx: Context, program: String? = null, seconds: Int? = null, target: Target? = null): Intent =
        Intent(ctx, CleaningService::class.java).setAction(CleaningService.START).apply { program?.let { putExtra("program", it) }; seconds?.let { putExtra("seconds", it) }; target?.let { putExtra("target", it.name) } }

    fun startLoose(ctx: Context, p: Program, seconds: Int) { loose = p; ContextCompat.startForegroundService(ctx, intent(ctx, p.id, seconds, p.target).putExtra("loose", true)) }

    fun pause() { if (now.value.phase != Phase.IDLE) { control.paused = !control.paused; changed?.invoke() } }
    fun stop() { control.stop = true }
    fun more(seconds: Int) { if (now.value.total > 0) { control.total += seconds; state.value = now.value.copy(total = control.total.toFloat()); changed?.invoke() } }
    fun live(step: Step?) { control.live = step }
    fun aim(ctx: Context, t: Target) { ctx.app.settings.target.value = t; if (now.value.phase != Phase.IDLE) control.target = t }
    fun power(ctx: Context, v: Float) { ctx.app.settings.power.value = v.coerceIn(0f, 1f); control.power = ctx.app.settings.power.value }

    /** La notification et les widgets se redessinent. */
    internal var changed: (() -> Unit)? = null
}
