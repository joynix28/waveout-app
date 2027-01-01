// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import io.github.joynix28.waveout.session.Session
import io.github.joynix28.waveout.ui.LocalDark
import io.github.joynix28.waveout.ui.Root
import io.github.joynix28.waveout.ui.WaveOutTheme
import io.github.joynix28.waveout.widget.Widgets
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    /** La page demandée par un raccourci ou un widget. */
    private val asked = mutableStateOf(-1)

    override fun attachBaseContext(base: Context) = super.attachBaseContext(Languages.wrap(base))

    override fun onCreate(saved: Bundle?) {
        super.onCreate(saved)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        if (saved == null) take(intent)
        setContent {
            WaveOutTheme {
                val dark = LocalDark.current
                // Les icônes du système suivent le thème choisi ici, pas celui du téléphone.
                SideEffect { val s = if (dark) SystemBarStyle.dark(0) else SystemBarStyle.light(0, 0); enableEdgeToEdge(s, s); if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false }
                Root(remember { asked })
            }
        }
        thread { Widgets.previews(applicationContext) }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); take(intent) }
    override fun onResume() { super.onResume(); app.power.look() }

    /** Cette page est ouverte à tous : on n'y lit que deux valeurs connues, un programme livré et un numéro de page. */
    private fun take(i: Intent?) {
        val p = runCatching { i?.getStringExtra("program") }.getOrNull()
        if (p != null && app.settings.welcomed.value && app.store.find(p) != null) Session.start(this, p)
        runCatching { i?.extras?.get("tab")?.toString()?.toIntOrNull() }.getOrNull()?.let { if (it in 0..4) asked.value = it }
        if (i?.action == "android.service.quicksettings.action.QS_TILE_PREFERENCES") asked.value = 0
    }
}
