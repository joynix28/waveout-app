// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.power

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import io.github.joynix28.waveout.BuildConfig
import io.github.joynix28.waveout.data.Settings
import io.github.joynix28.waveout.sound.Buzz
import io.github.joynix28.waveout.sound.Target
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import rikka.shizuku.Shizuku

/** Le mode Shizuku. Tout marche sans lui ; avec lui, WaveOut règle aussi ce qu'Android lui cache. */
class Power(private val ctx: Context, private val settings: Settings) {
    enum class State { MISSING, ASLEEP, ASK, REFUSED, LINKING, READY }

    private val now = MutableStateFlow(State.MISSING)
    val state: StateFlow<State> = now
    @Volatile private var helper: IHelper? = null
    private val kept = ctx.getSharedPreferences("restore", Context.MODE_PRIVATE)
    private val args by lazy { Shizuku.UserServiceArgs(ComponentName(ctx.packageName, Helper::class.java.name)).daemon(false).processNameSuffix("power").debuggable(BuildConfig.DEBUG).version(BuildConfig.VERSION_CODE).tag("waveout") }
    private val link = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) { helper = IHelper.Stub.asInterface(binder); now.value = State.READY; thread { restore() } }
        override fun onServiceDisconnected(name: ComponentName) { helper = null; look() }
    }

    init {
        runCatching {
            Shizuku.addBinderReceivedListenerSticky { look() }
            Shizuku.addBinderDeadListener { helper = null; look() }
            Shizuku.addRequestPermissionResultListener { _, _ -> look() }
        }
        look()
    }

    private fun installed() = runCatching { ctx.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0) }.isSuccess

    fun look() {
        now.value = when {
            !runCatching { Shizuku.pingBinder() }.getOrDefault(false) -> if (installed()) State.ASLEEP else State.MISSING
            runCatching { Shizuku.checkSelfPermission() }.getOrDefault(PackageManager.PERMISSION_DENIED) != PackageManager.PERMISSION_GRANTED -> if (runCatching { Shizuku.shouldShowRequestPermissionRationale() }.getOrDefault(false)) State.REFUSED else State.ASK
            helper != null -> State.READY
            settings.power1.value -> { runCatching { Shizuku.bindUserService(args, link) }; State.LINKING }
            else -> State.ASK
        }
    }

    fun turn(on: Boolean) {
        settings.power1.value = on
        if (on) { if (now.value == State.ASK) runCatching { if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) Shizuku.requestPermission(28) }; look() }
        else { thread { restore() }.join(800); helper = null; runCatching { Shizuku.unbindUserService(args, link, true) }; look() }
    }

    private val ready: IHelper? get() = helper?.takeIf { settings.power1.value }

    /** Avant une séance. Ce qui est changé est noté d'abord, pour être remis quoi qu'il arrive. */
    fun before(target: Target) {
        val h = ready ?: return
        runCatching {
            if (settings.quiet.value && h.quiet() == 0) { kept.edit().putBoolean("quiet", true).commit(); h.setQuiet(true) }
            if (settings.stereo.value && target != Target.EARPIECE) {
                if (h.mono() == 1) { kept.edit().putBoolean("mono", true).commit(); h.setMono(false) }
                val b = h.balance(); if (b != 0f) { kept.edit().putFloat("balance", b).commit(); h.setBalance(0f) }
            }
        }
    }

    /** Vibre malgré les réglages du téléphone. @return faux : à faire de la façon ordinaire */
    fun buzz(buzz: Buzz, millis: Long): Boolean {
        val h = ready ?: return false
        if (!settings.forceBuzz.value || buzz != Buzz.STRONG) return false
        return runCatching { h.buzz(millis) }.isSuccess
    }
    fun still() { runCatching { ready?.still() } }

    fun restore() {
        val h = helper ?: return
        runCatching {
            if (kept.getBoolean("quiet", false)) h.setQuiet(false)
            if (kept.getBoolean("mono", false)) h.setMono(true)
            if (kept.contains("balance")) h.setBalance(kept.getFloat("balance", 0f))
            kept.edit().remove("quiet").remove("mono").remove("balance").commit()
        }
    }

    fun report(): String? = runCatching { ready?.report() }.getOrNull()
}
