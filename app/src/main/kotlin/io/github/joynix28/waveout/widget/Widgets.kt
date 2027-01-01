// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import io.github.joynix28.waveout.BuildConfig
import io.github.joynix28.waveout.Languages
import io.github.joynix28.waveout.MainActivity
import io.github.joynix28.waveout.R
import io.github.joynix28.waveout.app
import io.github.joynix28.waveout.data.Lab
import io.github.joynix28.waveout.session.CleaningService
import io.github.joynix28.waveout.session.Phase
import io.github.joynix28.waveout.session.Session
import io.github.joynix28.waveout.sound.Buzz
import io.github.joynix28.waveout.sound.Target
import io.github.joynix28.waveout.ui.clockText
import io.github.joynix28.waveout.ui.label
import io.github.joynix28.waveout.ui.title
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import kotlin.math.pow
import kotlin.math.roundToInt

/** Un widget sait seulement remplir son dessin. RemoteViews plutôt que Glance : lui seul a un chrono qui tourne sans réveiller l'application. */
abstract class Widget(val layout: Int) : AppWidgetProvider() {
    abstract fun fill(c: Context, v: RemoteViews, wide: Int, high: Int)
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) { ids.forEach { draw(c, m, it) } }
    override fun onAppWidgetOptionsChanged(c: Context, m: AppWidgetManager, id: Int, o: Bundle?) = draw(c, m, id)
    fun draw(c: Context, m: AppWidgetManager, id: Int) {
        val o = m.getAppWidgetOptions(id)
        runCatching { m.updateAppWidget(id, view(c, o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250), o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110))) }
    }
    fun view(c: Context, wide: Int, high: Int): RemoteViews { val x = Languages.wrap(c); return RemoteViews(c.packageName, layout).also { it.setOnClickPendingIntent(android.R.id.background, Act.open(x)); fill(x, it, wide, high) } }
}

/** Ce que font les boutons. Chaque intention est explicite et figée : aucune autre application ne peut la changer. */
object Act {
    private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    fun open(c: Context, tab: Int = -1): PendingIntent = PendingIntent.getActivity(c, 100 + tab, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).apply { if (tab >= 0) putExtra("tab", tab) }, FLAGS)
    fun start(c: Context, program: String? = null): PendingIntent = PendingIntent.getForegroundService(c, 200 + (program?.hashCode() ?: 0), Session.intent(c, program), FLAGS)
    fun service(c: Context, a: String): PendingIntent = PendingIntent.getForegroundService(c, a.hashCode(), Intent(c, CleaningService::class.java).setAction(a), FLAGS)
    fun tap(c: Context, a: String): PendingIntent = PendingIntent.getBroadcast(c, a.hashCode(), Intent(c, Buttons::class.java).setAction(a), FLAGS)
}

/** Les petits réglages faits depuis un widget. */
class Buttons : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val s = c.app.settings; val a = i.action ?: return
        when {
            a == "power-" -> Session.power(c, ((s.power.value * 20).roundToInt() - 1) / 20f)
            a == "power+" -> Session.power(c, ((s.power.value * 20).roundToInt() + 1) / 20f)
            a == "time-" -> s.seconds.value = Times.all.lastOrNull { it < s.seconds.value } ?: Times.all.first()
            a == "time+" -> s.seconds.value = Times.all.firstOrNull { it > s.seconds.value } ?: Times.all.last()
            // Un demi-ton à la fois.
            a == "hz-" -> hz(c, 1 / 2f.pow(1 / 12f))
            a == "hz+" -> hz(c, 2f.pow(1 / 12f))
            a == "buzz" -> s.buzz.value = Buzz.entries[(s.buzz.value.ordinal + 1) % Buzz.entries.size]
            a == "tip" -> Tips.next(c)
            a.startsWith("aim:") -> Target.entries.firstOrNull { it.name == a.drop(4) }?.let { Session.aim(c, it) }
        }
        Widgets.refresh(c.app)
    }
    private fun hz(c: Context, by: Float) { val s = c.app.settings; s.labHz.value = (s.labHz.value * by).coerceIn(20f, 20000f).roundToInt().toFloat(); if (Session.now.value.program?.id == Lab.ID) Session.live(Lab.step(s)) }
}

object Times { val all = listOf(10, 15, 20, 30, 45, 60, 90, 120, 180, 300, 600, 900, 1800) }

object Tips {
    val all = listOf(R.string.tip_1, R.string.tip_2, R.string.tip_3, R.string.tip_4, R.string.tip_5, R.string.tip_6)
    private fun p(c: Context) = c.applicationContext.getSharedPreferences("restore", Context.MODE_PRIVATE)
    fun now(c: Context) = all[p(c).getInt("tip", 0) % all.size]
    fun next(c: Context) { p(c).edit().putInt("tip", (p(c).getInt("tip", 0) + 1) % all.size).apply() }
}

object Widgets {
    val all: List<Widget> by lazy { listOf(WaterWidget(), DustWidget(), FavouriteWidget(), TimerWidget(), ProgramsWidget(), SpeakersWidget(), PowerWidget(), DurationWidget(), FrequencyWidget(), LastWidget(), WeekWidget(), TipWidget(), BoardWidget(), CheckWidget(), BuzzWidget()) }

    fun refresh(c: Context) {
        val m = AppWidgetManager.getInstance(c) ?: return
        all.forEach { w -> runCatching { m.getAppWidgetIds(ComponentName(c, w.javaClass)).forEach { w.draw(c, m, it) } } }
    }

    /** Android 15 et plus montre dans sa liste le vrai dessin du widget, avec les couleurs du téléphone. Il en accepte peu à la fois : on reprend où l'on s'était arrêté. */
    fun previews(c: Context) {
        if (Build.VERSION.SDK_INT < 35) return
        val m = AppWidgetManager.getInstance(c) ?: return; val done = c.app.settings.previews; val base = BuildConfig.VERSION_CODE * 100
        var n = if (done.value >= base) done.value - base else 0
        while (n < all.size) { val w = all[n]; if (!runCatching { m.setWidgetPreview(ComponentName(c, w.javaClass), AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN, w.view(c, 300, 200)) }.getOrDefault(false)) break; n++ }
        done.value = base + n
    }

    /** Les textes sont posés ici plutôt que laissés au dessin : l'écran d'accueil les lirait dans la langue du téléphone, pas dans celle choisie pour WaveOut. */
    private val names = mapOf(R.id.t_all to R.id.t_all_text, R.id.t_bottom to R.id.t_bottom_text, R.id.t_top to R.id.t_top_text, R.id.t_ear to R.id.t_ear_text, R.id.p_water to R.id.p_water_text, R.id.p_dust to R.id.p_dust_text, R.id.p_full to R.id.p_full_text, R.id.p_earpiece to R.id.p_earpiece_text, R.id.p_mesh to R.id.p_mesh_text, R.id.p_gentle to R.id.p_gentle_text)

    val running get() = Session.now.value.phase != Phase.IDLE
    fun clock(v: RemoteViews, other: Int? = null) {
        val n = Session.now.value; val on = running && n.total > 0
        v.setViewVisibility(R.id.clock, if (on) View.VISIBLE else View.GONE)
        other?.let { v.setViewVisibility(it, if (on) View.GONE else View.VISIBLE) }
        v.setChronometerCountDown(R.id.clock, true)
        v.setChronometer(R.id.clock, SystemClock.elapsedRealtime() + (n.left * 1000).toLong(), null, on && n.phase == Phase.RUNNING)
    }
    fun timer(c: Context, v: RemoteViews, wide: Int) {
        val n = Session.now.value; val s = c.app.settings
        v.setTextViewText(R.id.title, if (running) n.program?.title(c) else (c.app.store.find(s.program.value)?.title(c) ?: c.getString(R.string.app_name)))
        v.setTextViewText(R.id.ready, if (running) c.getString(R.string.cleaning) else clockText(s.seconds.value.toFloat())); clock(v, R.id.ready)
        v.setViewVisibility(R.id.pause, if (running) View.VISIBLE else View.GONE); v.setViewVisibility(R.id.more, if (running && n.total > 0 && wide > 230) View.VISIBLE else View.GONE)
        v.setOnClickPendingIntent(R.id.pause, Act.service(c, CleaningService.PAUSE)); v.setOnClickPendingIntent(R.id.more, Act.service(c, CleaningService.MORE))
        play(c, v, Act.start(c))
    }
    fun play(c: Context, v: RemoteViews, start: PendingIntent) {
        v.setOnClickPendingIntent(R.id.play, if (running) Act.service(c, CleaningService.STOP) else start)
        v.setContentDescription(R.id.play, c.getString(if (running) R.string.stop else R.string.start))
    }
    fun speakers(c: Context, v: RemoteViews) = listOf(R.id.t_all to Target.ALL, R.id.t_bottom to Target.BOTTOM, R.id.t_top to Target.TOP, R.id.t_ear to Target.EARPIECE).forEach { (id, t) ->
        v.setTextViewText(names.getValue(id), c.getString(when (t) { Target.BOTTOM -> R.string.target_bottom_short; Target.TOP -> R.string.target_top_short; Target.EARPIECE -> R.string.target_earpiece_short; else -> R.string.target_all_short }))
        v.setOnClickPendingIntent(id, Act.tap(c, "aim:${t.name}")); v.setInt(id, "setBackgroundResource", if (c.app.settings.target.value == t) R.drawable.w_on_card else R.drawable.w_soft_card)
    }
    fun programs(c: Context, v: RemoteViews, all: List<Pair<Int, String>>) = all.forEach { (id, p) ->
        val mine = running && Session.now.value.program?.id == p; v.setTextViewText(names.getValue(id), c.app.store.find(p)?.title(c))
        v.setOnClickPendingIntent(id, if (mine) Act.service(c, CleaningService.STOP) else Act.start(c, p)); v.setInt(id, "setBackgroundResource", if (mine) R.drawable.w_on_card else R.drawable.w_soft_card)
    }
    fun stepper(c: Context, v: RemoteViews, name: Int, value: String, minus: String, plus: String) { v.setTextViewText(R.id.label, c.getString(name)); v.setTextViewText(R.id.value, value); v.setOnClickPendingIntent(R.id.minus, Act.tap(c, minus)); v.setOnClickPendingIntent(R.id.plus, Act.tap(c, plus)) }
}

/** Un seul grand bouton. Étroit ou bas, il ne garde que l'essentiel. */
abstract class OneWidget(layout: Int, private val program: String?) : Widget(layout) {
    override fun fill(c: Context, v: RemoteViews, wide: Int, high: Int) {
        val mine = Widgets.running && (program == null || Session.now.value.program?.id == program)
        v.setViewVisibility(R.id.sub, if (high > 90 && !mine) View.VISIBLE else View.GONE); v.setViewVisibility(R.id.title, if (high > 60 && wide > 60) View.VISIBLE else View.GONE)
        v.setTextViewText(R.id.title, c.getString(if (mine) R.string.stop else if (program == null) R.string.start else if (program == "dust") R.string.p_dust else R.string.p_water))
        if (program != null) v.setTextViewText(R.id.sub, c.getString(if (program == "dust") R.string.k_dust else R.string.k_water))
        if (mine) Widgets.clock(v, R.id.icon)
        v.setOnClickPendingIntent(android.R.id.background, if (mine) Act.service(c, CleaningService.STOP) else Act.start(c, program))
        v.setContentDescription(android.R.id.background, c.getString(if (mine) R.string.stop else R.string.start))
        if (program == null && !mine) v.setTextViewText(R.id.sub, c.app.store.find(c.app.settings.program.value)?.title(c))
    }
}
class WaterWidget : OneWidget(R.layout.w_water, "water")
class DustWidget : OneWidget(R.layout.w_dust, "dust")
class FavouriteWidget : OneWidget(R.layout.w_favourite, null)

class TimerWidget : Widget(R.layout.w_timer) { override fun fill(c: Context, v: RemoteViews, wide: Int, high: Int) = Widgets.timer(c, v, wide) }

class ProgramsWidget : Widget(R.layout.w_programs) {
    override fun fill(c: Context, v: RemoteViews, wide: Int, high: Int) = Widgets.programs(c, v, listOf(R.id.p_water to "water", R.id.p_dust to "dust", R.id.p_full to "full", R.id.p_earpiece to "earpiece", R.id.p_mesh to "mesh", R.id.p_gentle to "gentle"))
}

class SpeakersWidget : Widget(R.layout.w_speakers) { override fun fill(c: Context, v: RemoteViews, wide: Int, high: Int) = Widgets.speakers(c, v) }

class PowerWidget : Widget(R.layout.w_power) {
    override fun fill(c: Context, v: RemoteViews, wide: Int, high: Int) { Widgets.stepper(c, v, R.string.power, "${(c.app.settings.power.value * 100).roundToInt()} %", "power-", "power+"); Widgets.play(c, v, Act.start(c)) }
}
class DurationWidget : Widget(R.layout.w_duration) {
    override fun fill(c: Context, v: RemoteViews, wide: Int, high: Int) { Widgets.stepper(c, v, R.string.duration, clockText(c.app.settings.seconds.value.toFloat()), "time-", "time+"); Widgets.play(c, v, Act.start(c)) }
}
class FrequencyWidget : Widget(R.layout.w_frequency) {
    override fun fill(c: Context, v: RemoteViews, wide: Int, high: Int) { Widgets.stepper(c, v, R.string.frequency, "${c.app.settings.labHz.value.roundToInt()} Hz", "hz-", "hz+"); Widgets.play(c, v, Act.start(c, Lab.ID)) }
}

class LastWidget : Widget(R.layout.w_last) {
    override fun fill(c: Context, v: RemoteViews, wide: Int, high: Int) {
        val p = c.app.store.past.value.firstOrNull(); v.setTextViewText(R.id.label, c.getString(R.string.w_last))
        v.setTextViewText(R.id.title, if (p == null) c.getString(R.string.none_yet) else p.title ?: c.app.store.find(p.program)?.title(c) ?: c.getString(R.string.app_name))
        v.setTextViewText(R.id.sub, if (p == null) c.getString(R.string.w_last_empty) else clockText(p.seconds.toFloat()) + " · " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, c.resources.configuration.locales[0]).format(Date(p.at)))
        v.setViewVisibility(R.id.label, if (high > 70) View.VISIBLE else View.GONE)
        v.setOnClickPendingIntent(android.R.id.background, Act.open(c, 4))
    }
}

class WeekWidget : Widget(R.layout.w_week) {
    override fun fill(c: Context, v: RemoteViews, wide: Int, high: Int) {
        val days = week(c.app.store.past.value.map { it.at to it.seconds })
        v.setTextViewText(R.id.label, c.getString(R.string.w_week))
        val b = Bitmap.createBitmap(700, 300, Bitmap.Config.ARGB_8888); val g = Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG); val top = (days.max()).coerceAtLeast(60)
        val strong = c.getColor(R.color.w_strong); val soft = c.getColor(R.color.w_soft)
        days.forEachIndexed { i, s -> val x = i * 100f; p.color = soft; g.drawRoundRect(x + 18, 0f, x + 82, 300f, 32f, 32f, p); if (s > 0) { p.color = strong; g.drawRoundRect(x + 18, 300f - (300f * s / top).coerceAtLeast(64f), x + 82, 300f, 32f, 32f, p) } }
        v.setImageViewBitmap(R.id.chart, b); v.setOnClickPendingIntent(android.R.id.background, Act.open(c, 4))
    }
}
/** Les secondes de nettoyage des sept derniers jours, aujourd'hui en dernier. */
fun week(past: List<Pair<Long, Int>>, now: Long = System.currentTimeMillis()): List<Int> {
    val c = Calendar.getInstance().apply { timeInMillis = now; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
    return List(7) { k -> val from = (c.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, k - 6) }; val to = (from.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }; past.filter { it.first >= from.timeInMillis && it.first < to.timeInMillis }.sumOf { it.second } }
}

class TipWidget : Widget(R.layout.w_tip) {
    override fun fill(c: Context, v: RemoteViews, wide: Int, high: Int) { v.setTextViewText(R.id.title, c.getString(Tips.now(c))); v.setOnClickPendingIntent(R.id.plus, Act.tap(c, "tip")) }
}

class BoardWidget : Widget(R.layout.w_board) {
    override fun fill(c: Context, v: RemoteViews, wide: Int, high: Int) {
        Widgets.timer(c, v, wide); Widgets.speakers(c, v)
        Widgets.programs(c, v, listOf(R.id.p_water to "water", R.id.p_dust to "dust", R.id.p_full to "full"))
        Widgets.stepper(c, v, R.string.power, "${(c.app.settings.power.value * 100).roundToInt()} %", "power-", "power+")
    }
}

class CheckWidget : Widget(R.layout.w_check) {
    override fun fill(c: Context, v: RemoteViews, wide: Int, high: Int) { v.setTextViewText(R.id.title, c.getString(R.string.w_check)); v.setViewVisibility(R.id.sub, View.GONE); v.setViewVisibility(R.id.title, if (high > 60 && wide > 60) View.VISIBLE else View.GONE); v.setOnClickPendingIntent(android.R.id.background, Act.open(c, 3)) }
}

class BuzzWidget : Widget(R.layout.w_buzz) {
    override fun fill(c: Context, v: RemoteViews, wide: Int, high: Int) { v.setTextViewText(R.id.title, c.getString(R.string.vibration)); v.setTextViewText(R.id.sub, c.getString(c.app.settings.buzz.value.label)); v.setViewVisibility(R.id.title, if (high > 90) View.VISIBLE else View.GONE); v.setOnClickPendingIntent(android.R.id.background, Act.tap(c, "buzz")) }
}
