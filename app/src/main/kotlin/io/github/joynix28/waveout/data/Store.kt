// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.data

import android.content.Context
import io.github.joynix28.waveout.sound.Buzz
import io.github.joynix28.waveout.sound.Kind
import io.github.joynix28.waveout.sound.Part
import io.github.joynix28.waveout.sound.Program
import io.github.joynix28.waveout.sound.Programs
import io.github.joynix28.waveout.sound.Step
import io.github.joynix28.waveout.sound.Target
import io.github.joynix28.waveout.sound.Wave
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Une séance passée. */
data class Past(val at: Long, val program: String, val title: String?, val seconds: Int, val target: Target, val done: Boolean)

/** Ce que l'on a fait et ce que l'on a créé : deux petits fichiers, dans le dossier privé de l'application. */
class Store(ctx: Context) {
    private val pastFile = File(ctx.filesDir, "history.json")
    private val ownFile = File(ctx.filesDir, "programs.json")
    private val pastState = MutableStateFlow(read(pastFile) { Past(it.getLong("at"), it.getString("program"), it.optString("title").ifEmpty { null }, it.getInt("seconds"), enumOr(it.optString("target"), Target.ALL), it.optBoolean("done")) })
    private val ownState = MutableStateFlow(read(ownFile, ::program))
    val past: StateFlow<List<Past>> = pastState
    val own: StateFlow<List<Program>> = ownState

    fun find(id: String): Program? = Programs.all.firstOrNull { it.id == id } ?: ownState.value.firstOrNull { it.id == id }

    @Synchronized fun add(p: Past) { pastState.value = (listOf(p) + pastState.value).take(300); write(pastFile, pastState.value) { o, x -> o.put("at", x.at).put("program", x.program).put("title", x.title ?: "").put("seconds", x.seconds).put("target", x.target.name).put("done", x.done) } }
    @Synchronized fun clearPast() { pastState.value = emptyList(); pastFile.delete() }
    @Synchronized fun save(p: Program) { ownState.value = ownState.value.filter { it.id != p.id } + p; writeOwn() }
    @Synchronized fun delete(id: String) { ownState.value = ownState.value.filter { it.id != id }; writeOwn() }

    private fun writeOwn() = write(ownFile, ownState.value) { o, p ->
        o.put("id", p.id).put("title", p.title).put("seconds", p.seconds).put("target", p.target.name).put("buzz", p.buzz.name)
        o.put("steps", JSONArray().apply { p.steps.forEach { s -> put(JSONObject().put("part", s.part.name).put("seconds", s.seconds).put("from", s.from).put("to", s.to).put("period", s.period).put("pulse", s.pulse).put("duty", s.duty).put("wave", s.wave.name).put("level", s.level)) } })
    }

    private fun program(o: JSONObject): Program {
        val a = o.getJSONArray("steps")
        val steps = List(a.length()) { i -> a.getJSONObject(i).let { s -> Step(enumOr(s.optString("part"), Part.TONE), s.getDouble("seconds").coerceIn(0.5, 3600.0), s.getDouble("from").coerceIn(20.0, 20000.0), s.getDouble("to").coerceIn(20.0, 20000.0), s.optDouble("period", 0.0).coerceIn(0.0, 600.0), s.optDouble("pulse", 0.0).coerceIn(0.0, 50.0), s.optDouble("duty", 0.6).coerceIn(0.05, 1.0), enumOr(s.optString("wave"), Wave.SINE), s.optDouble("level", 1.0).coerceIn(0.0, 1.0)) } }
        require(steps.isNotEmpty())
        return Program(o.getString("id"), Kind.OWN, steps, o.getInt("seconds").coerceIn(5, 1800), enumOr(o.optString("target"), Target.ALL), enumOr(o.optString("buzz"), Buzz.STRONG), o.getString("title"))
    }

    private inline fun <reified E : Enum<E>> enumOr(name: String, other: E): E = enumValues<E>().firstOrNull { it.name == name } ?: other

    /** Une ligne abîmée est sautée, le reste est gardé. */
    private fun <T> read(f: File, make: (JSONObject) -> T): List<T> = runCatching { val a = JSONArray(f.readText()); (0 until a.length()).mapNotNull { runCatching { make(a.getJSONObject(it)) }.getOrNull() } }.getOrDefault(emptyList())

    /** À côté d'abord, puis à sa place : une coupure au mauvais moment ne perd rien. */
    private fun <T> write(f: File, all: List<T>, put: (JSONObject, T) -> Unit) { runCatching { val near = File(f.path + ".new"); near.writeText(JSONArray().apply { all.forEach { x -> put(JSONObject().also { put(it, x) }) } }.toString()); near.renameTo(f) } }
}
