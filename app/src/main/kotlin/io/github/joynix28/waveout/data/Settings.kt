// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.data

import android.content.Context
import android.content.SharedPreferences
import io.github.joynix28.waveout.sound.Buzz
import io.github.joynix28.waveout.sound.Pcm
import io.github.joynix28.waveout.sound.Target
import io.github.joynix28.waveout.sound.Wave
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Un réglage : sa valeur, suivie en direct, et gardée sur le téléphone. */
class Pref<T>(first: T, private val save: (T) -> Unit) {
    private val state = MutableStateFlow(first)
    val flow: StateFlow<T> = state
    var value: T get() = state.value; set(v) { if (v != state.value) { state.value = v; save(v) } }
}

enum class Look { SYSTEM, LIGHT, DARK, BLACK }

class Settings(ctx: Context) {
    private val p: SharedPreferences = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private fun flag(k: String, d: Boolean) = Pref(p.getBoolean(k, d)) { p.edit().putBoolean(k, it).apply() }
    private fun whole(k: String, d: Int) = Pref(p.getInt(k, d)) { p.edit().putInt(k, it).apply() }
    private fun real(k: String, d: Float) = Pref(p.getFloat(k, d)) { p.edit().putFloat(k, it).apply() }
    private fun text(k: String, d: String) = Pref(p.getString(k, d) ?: d) { p.edit().putString(k, it).apply() }
    private inline fun <reified E : Enum<E>> pick(k: String, d: E) = Pref(enumValues<E>().firstOrNull { it.name == p.getString(k, null) } ?: d) { p.edit().putString(k, it.name).apply() }

    val welcomed = flag("welcomed", false)

    // La séance
    val program = text("program", "water")
    val seconds = whole("seconds", 60)
    val target = pick("target", Target.ALL)
    val buzz = pick("buzz", Buzz.STRONG)
    /** De 0 à 1, très fin : voir Player.gain. */
    val power = real("power", 0.9f)
    val boost = real("boost", 0f)
    /** Monter le volume du téléphone le temps de la séance. */
    val raise = flag("raise", true)
    val raiseTo = whole("raiseTo", 100)
    val swapped = flag("swapped", false)
    val countdown = flag("countdown", false)
    val chime = flag("chime", true)
    val keepOn = flag("keepOn", true)

    // Le son
    val rate = whole("rate", 48000)
    val pcm = pick("pcm", Pcm.FLOAT)

    // Le labo
    val labHz = real("labHz", 165f)
    val labTo = real("labTo", 600f)
    val labWave = pick("labWave", Wave.SINE)
    val labShape = pick("labShape", Shape.STEADY)
    val labPulse = real("labPulse", 4f)
    val labDuty = real("labDuty", 0.6f)
    val labPeriod = real("labPeriod", 4f)
    /** 0 : jusqu'à ce qu'on l'arrête. */
    val labSeconds = whole("labSeconds", 0)

    // L'apparence
    val look = pick("look", Look.SYSTEM)
    val dynamic = flag("dynamic", true)
    val hue = real("hue", 225f)
    val glass = flag("glass", true)
    val motion = flag("motion", true)
    /** Vide : celle du téléphone. */
    val language = text("language", "")

    // Avec Shizuku
    val power1 = flag("shizuku", false)
    val forceBuzz = flag("forceBuzz", true)
    val quiet = flag("quiet", true)
    val stereo = flag("stereo", true)

    /** La référence du micro, haut-parleur sec : une ligne de nombres par sortie. */
    val reference = text("reference", "")
    val previews = whole("previews", 0)
}
