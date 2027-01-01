// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.session

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.joynix28.waveout.MainActivity

/** Un carreau des réglages rapides : lance un programme, ou arrête la séance. */
open class ProgramTile(private val program: String) : TileService() {
    override fun onStartListening() = show()
    override fun onClick() {
        if (Session.now.value.phase != Phase.IDLE) Session.stop()
        else runCatching { Session.start(this, program) }.onFailure { open() }
        show()
    }
    private fun show() { qsTile?.apply { val n = Session.now.value; state = if (n.phase != Phase.IDLE && n.program?.id == program) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE; updateTile() } }
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun open() {
        val i = Intent(this, MainActivity::class.java).putExtra("program", program).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(PendingIntent.getActivity(this, program.hashCode(), i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)) else @Suppress("DEPRECATION") startActivityAndCollapse(i)
    }
}
class WaterTile : ProgramTile("water")
class DustTile : ProgramTile("dust")
