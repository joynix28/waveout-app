// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout

import android.app.Application
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import io.github.joynix28.waveout.data.Settings
import io.github.joynix28.waveout.data.Store
import io.github.joynix28.waveout.power.Power
import io.github.joynix28.waveout.sound.Volume
import io.github.joynix28.waveout.widget.Widgets
import java.util.Locale

class App : Application() {
    lateinit var settings: Settings; private set
    lateinit var store: Store; private set
    lateinit var power: Power; private set

    override fun onCreate() {
        super.onCreate()
        settings = Settings(this); store = Store(this); power = Power(this, settings)
        // Une séance coupée net a pu laisser le volume en haut.
        Volume(this).restore()
        Widgets.refresh(this)
    }
}

val Context.app: App get() = applicationContext as App

object Languages {
    val all = listOf("fr", "en", "de", "es", "it", "pt", "nl")

    fun set(ctx: Context, tag: String) {
        ctx.app.settings.language.value = tag
        if (Build.VERSION.SDK_INT >= 33) ctx.getSystemService(LocaleManager::class.java).applicationLocales = if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
    }

    /** Le réglage d'Android peut avoir changé hors de l'application. */
    fun current(ctx: Context): String = if (Build.VERSION.SDK_INT >= 33) ctx.getSystemService(LocaleManager::class.java).applicationLocales.let { if (it.isEmpty) "" else it[0].language } else ctx.app.settings.language.value

    /** Avant Android 13, la langue choisie se pose sur chaque contexte. */
    fun wrap(ctx: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return ctx
        val tag = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE).getString("language", "").orEmpty()
        if (tag.isEmpty()) return ctx
        return ctx.createConfigurationContext(Configuration(ctx.resources.configuration).apply { setLocales(LocaleList(Locale.forLanguageTag(tag))) })
    }
}
