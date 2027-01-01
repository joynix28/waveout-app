// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.power

import android.os.Build
import androidx.annotation.Keep
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/**
 * Tourne avec les droits d'adb, dans le processus que Shizuku ouvre, et seulement si l'on a dit oui.
 * Chaque fonction lance une commande d'Android connue d'avance ; rien de ce qui vient de l'extérieur n'y entre.
 */
@Keep
class Helper : IHelper.Stub() {
    override fun destroy() { still(); exitProcess(0) }

    override fun buzz(millis: Long) {
        val ms = millis.coerceIn(50, 60_000).toString()
        if (Build.VERSION.SDK_INT >= 31) run("cmd", "vibrator_manager", "synced", "-f", "-d", "waveout", "oneshot", "-a", ms, "255")
        else run("cmd", "vibrator", "vibrate", "-f", ms, "waveout")
    }

    override fun still() { if (Build.VERSION.SDK_INT >= 31) run("cmd", "vibrator_manager", "cancel") else run("cmd", "vibrator", "cancel") }
    override fun quiet(): Int = run("settings", "get", "global", "zen_mode").trim().toIntOrNull() ?: 0
    override fun setQuiet(on: Boolean) { run("cmd", "notification", "set_dnd", if (on) "priority" else "off") }
    override fun mono(): Int = run("settings", "get", "system", "master_mono").trim().toIntOrNull() ?: 0
    override fun setMono(on: Boolean) { run("settings", "put", "system", "master_mono", if (on) "1" else "0") }
    override fun balance(): Float = run("settings", "get", "system", "master_balance").trim().toFloatOrNull() ?: 0f
    override fun setBalance(value: Float) { run("settings", "put", "system", "master_balance", value.coerceIn(-1f, 1f).toString()) }

    override fun report(): String {
        val keep = Regex("(?i)(devices?:|speaker|earpiece|master|mono|balance|sample rate|hal format|volume|mode|stream_music|stream_voice)")
        return run("dumpsys", "audio").lineSequence().filter { keep.containsMatchIn(it) }.map { it.trim() }.distinct().take(120).joinToString("\n").take(12_000)
    }

    private fun run(vararg line: String): String = runCatching {
        val p = ProcessBuilder(*line).redirectErrorStream(true).start()
        val said = p.inputStream.bufferedReader().use { it.readText() }
        if (!p.waitFor(5, TimeUnit.SECONDS)) p.destroy()
        said
    }.getOrDefault("")
}
