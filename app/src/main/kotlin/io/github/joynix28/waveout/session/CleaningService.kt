// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.session

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import io.github.joynix28.waveout.MainActivity
import io.github.joynix28.waveout.Languages
import io.github.joynix28.waveout.R
import io.github.joynix28.waveout.app
import io.github.joynix28.waveout.data.Lab
import io.github.joynix28.waveout.data.Past
import io.github.joynix28.waveout.sound.Buzz
import io.github.joynix28.waveout.sound.End
import io.github.joynix28.waveout.sound.Motor
import io.github.joynix28.waveout.sound.Outputs
import io.github.joynix28.waveout.sound.Player
import io.github.joynix28.waveout.sound.Program
import io.github.joynix28.waveout.sound.Programs
import io.github.joynix28.waveout.sound.Target
import io.github.joynix28.waveout.sound.Volume
import io.github.joynix28.waveout.ui.title
import io.github.joynix28.waveout.widget.Widgets
import kotlin.concurrent.thread

/** Joue la séance, écran allumé ou non, avec sa notification. */
class CleaningService : Service() {
    companion object {
        const val START = "start"; const val PAUSE = "pause"; const val STOP = "stop"; const val MORE = "more"
        private const val CHANNEL = "session"; private const val ID = 1
    }

    private val main = Handler(Looper.getMainLooper())
    private lateinit var audio: AudioManager
    private lateinit var session: MediaSession
    private lateinit var motor: Motor
    private lateinit var volume: Volume
    private var focus: AudioFocusRequest? = null
    private var worker: Thread? = null
    /** Chaque séance a son numéro : la fin d'une ancienne n'arrête pas la nouvelle. */
    private var run = 0
    private var byFocus = false
    private var buzz = Buzz.OFF
    private val shaker = Runnable { shake() }

    override fun attachBaseContext(base: Context) = super.attachBaseContext(Languages.wrap(base))
    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        audio = getSystemService(AudioManager::class.java); motor = Motor(this); volume = Volume(this)
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.channel), NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
        session = MediaSession(this, "WaveOut").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() { if (Session.control.paused) Session.pause() }
                override fun onPause() { if (!Session.control.paused) Session.pause() }
                override fun onStop() = Session.stop()
            })
        }
        Session.changed = { main.post { changed() } }
    }

    override fun onStartCommand(i: Intent?, flags: Int, startId: Int): Int {
        when (i?.action) {
            START -> start(i)
            PAUSE -> { front(); if (worker == null) leave() else Session.pause() }
            MORE -> { front(); if (worker == null) leave() else Session.more(30) }
            else -> { front(); if (worker == null) leave() else Session.stop() }
        }
        return START_NOT_STICKY
    }

    private fun start(i: Intent) {
        val set = app.settings
        val loose = i.getBooleanExtra("loose", false)
        val id = i.getStringExtra("program") ?: set.program.value
        val p: Program = (if (loose) Session.loose else null) ?: (if (id == Lab.ID) Lab.program(set) else app.store.find(id)) ?: Programs.water
        val seconds = i.getIntExtra("seconds", if (i.hasExtra("program")) p.seconds else set.seconds.value)
        val asked = i.getStringExtra("target")?.let { n -> Target.entries.firstOrNull { it.name == n } }
        // Un programme fait pour une sortie précise la garde ; les autres suivent le choix de l'accueil.
        val target = (asked ?: if (p.target != Target.ALL) p.target else set.target.value).let { if (it == Target.EARPIECE && !Outputs.hasEarpiece(this)) Target.TOP else it }
        val c = Session.control
        val old = worker; val mine = ++run
        c.stop = true; old?.join(600)
        c.stop = false; c.paused = false; c.total = seconds.toDouble(); c.target = target; c.power = set.power.value; c.boost = set.boost.value; c.swapped = set.swapped.value
        if (!loose) c.live = null
        Session.state.value = Now(Phase.RUNNING, p, total = seconds.toFloat(), target = target, quiet = loose)
        front()
        if (audio.mode != AudioManager.MODE_NORMAL && audio.mode != AudioManager.MODE_IN_COMMUNICATION || !takeFocus()) { over(mine, End.FAILED, 0f); return }
        byFocus = false
        buzz = if (loose && p.buzz == Buzz.OFF) Buzz.OFF else if (p.buzz == Buzz.OFF && !p.silent) Buzz.OFF else if (set.buzz.value == Buzz.OFF && p.silent) Buzz.STRONG else set.buzz.value
        changed()
        worker = thread(name = "waveout") {
            val lock = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "waveout:session").apply { setReferenceCounted(false); acquire((if (seconds > 0) seconds + 600 else 3600) * 1000L) }
            app.power.before(target)
            if (set.raise.value && !p.silent) volume.raise(target, set.raiseTo.value)
            if (buzz != Buzz.OFF) main.post { shake() }
            var at = 0f; var last = 0L
            val end = runCatching {
                Player(this, p, c, set.rate.value, set.pcm.value).run { t ->
                    at = t.elapsed.toFloat()
                    // Vingt fois par seconde suffit à l'œil.
                    val ms = SystemClock.elapsedRealtime()
                    if (ms - last >= 50 && mine == run) { last = ms; Session.state.value = Session.state.value.copy(phase = if (c.paused) Phase.PAUSED else Phase.RUNNING, elapsed = at, total = c.total.toFloat(), hz = t.hz.toFloat(), part = t.part, target = c.target, outputs = t.outputs) }
                }
            }.getOrDefault(End.FAILED)
            volume.restore(); app.power.still(); app.power.restore()
            runCatching { lock.release() }
            main.post { over(mine, end, at) }
        }
    }

    private fun over(mine: Int, end: End, at: Float) {
        val n = Session.state.value
        if (mine == run) {
            worker = null; motor.stop(); main.removeCallbacks(shaker)
            focus?.let { audio.abandonAudioFocusRequest(it) }; focus = null
            Session.control.live = null
            if (!n.quiet && at >= 3) app.store.add(Past(System.currentTimeMillis(), n.program?.id ?: "water", n.program?.title, at.toInt(), n.target, end == End.DONE))
            Session.state.value = Now(program = n.program, elapsed = at, total = n.total, target = n.target, quiet = n.quiet, end = end)
            if (end == End.DONE && !n.quiet && app.settings.chime.value) Chime.play(this)
            session.isActive = false
            leave()
            Widgets.refresh(app)
        }
    }

    /** Shizuku fait vibrer par tranches : on les enchaîne ; sinon, le moteur répète tout seul. */
    private fun shake() {
        if (worker == null || Session.control.paused) return
        if (app.power.buzz(buzz, 4000)) main.postDelayed(shaker, 3900) else motor.start(buzz)
    }

    private fun takeFocus(): Boolean {
        focus?.let { audio.abandonAudioFocusRequest(it) }
        val r = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setOnAudioFocusChangeListener({ c ->
                when (c) {
                    AudioManager.AUDIOFOCUS_LOSS -> Session.stop()
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> if (!Session.control.paused) { byFocus = true; Session.pause() }
                    AudioManager.AUDIOFOCUS_GAIN -> if (byFocus && Session.control.paused) { byFocus = false; Session.pause() }
                }
            }, main).build()
        focus = r
        return audio.requestAudioFocus(r) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun changed() {
        if (worker == null && Session.state.value.phase == Phase.IDLE) return
        val paused = Session.control.paused
        Session.state.value = Session.state.value.copy(phase = if (paused) Phase.PAUSED else Phase.RUNNING)
        if (paused) { motor.stop(); app.power.still() } else if (buzz != Buzz.OFF && worker != null) { main.removeCallbacks(shaker); shake() }
        front(); Widgets.refresh(app)
    }

    private fun front() {
        val n = note()
        runCatching { if (Build.VERSION.SDK_INT >= 29) startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) else startForeground(ID, n) }
    }

    private fun leave() { stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }

    private fun note(): Notification {
        val s = Session.state.value; val paused = Session.control.paused; val running = s.phase != Phase.IDLE
        val name = s.program?.title(this) ?: getString(R.string.app_name)
        val ms = (s.elapsed * 1000).toLong()
        session.setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, name).putString(MediaMetadata.METADATA_KEY_ARTIST, getString(R.string.app_name)).putLong(MediaMetadata.METADATA_KEY_DURATION, if (s.total > 0) (s.total * 1000).toLong() else -1).build())
        session.setPlaybackState(PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_STOP or PlaybackState.ACTION_PLAY_PAUSE).setState(if (paused) PlaybackState.STATE_PAUSED else PlaybackState.STATE_PLAYING, ms, if (paused) 0f else 1f).build())
        session.isActive = running
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
        val b = Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_drop).setContentTitle(name).setContentText(getString(if (paused) R.string.paused else R.string.cleaning)).setContentIntent(open)
            .setOngoing(running).setVisibility(Notification.VISIBILITY_PUBLIC).setCategory(Notification.CATEGORY_PROGRESS).setOnlyAlertOnce(true)
            .setDeleteIntent(act(STOP))
            .addAction(button(if (paused) R.drawable.ic_play_arrow else R.drawable.ic_pause, if (paused) R.string.resume else R.string.pause, PAUSE))
            .addAction(button(R.drawable.ic_close, R.string.stop, STOP))
        if (s.total > 0) b.addAction(button(R.drawable.ic_add, R.string.more_time, MORE))
        b.style = Notification.MediaStyle().setMediaSession(session.sessionToken).setShowActionsInCompactView(0, 1)
        if (Build.VERSION.SDK_INT >= 31) b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        // Le compte à rebours vit dans la notification sans qu'on la redessine.
        if (running && !paused && s.total > 0) b.setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true).setWhen(System.currentTimeMillis() + (s.left * 1000).toLong()) else b.setShowWhen(false)
        return b.build()
    }

    private fun act(a: String) = PendingIntent.getService(this, a.hashCode(), Intent(this, CleaningService::class.java).setAction(a), PendingIntent.FLAG_IMMUTABLE)
    private fun button(icon: Int, label: Int, a: String) = Notification.Action.Builder(Icon.createWithResource(this, icon), getString(label), act(a)).build()

    override fun onDestroy() {
        Session.changed = null; Session.control.stop = true; main.removeCallbacks(shaker); motor.stop()
        if (worker != null) { worker?.join(600); worker = null; volume.restore(); Session.state.value = Now(); focus?.let { audio.abandonAudioFocusRequest(it) } }
        session.release(); super.onDestroy()
    }
}
