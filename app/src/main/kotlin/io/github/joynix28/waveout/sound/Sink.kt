// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Les sorties du téléphone, telles qu'Android les annonce. */
object Outputs {
    private val headphones = setOf(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_HEARING_AID, 26, 27, 30)
    fun find(ctx: Context, type: Int): AudioDeviceInfo? = ctx.getSystemService(AudioManager::class.java).getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.type == type }
    fun hasEarpiece(ctx: Context) = find(ctx, AudioDeviceInfo.TYPE_BUILTIN_EARPIECE) != null
    /** Ce qui se porte à l'oreille : un son aussi fort n'y a rien à faire. */
    fun worn(d: AudioDeviceInfo?) = d != null && d.type in headphones
    fun wornConnected(ctx: Context) = ctx.getSystemService(AudioManager::class.java).getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in headphones }
}

/**
 * La sortie du son : une piste vers le haut-parleur, une vers l'écouteur, ou les deux à la fois.
 * Chaque piste demande sa sortie à Android ; [routed] dit celle qu'il a vraiment donnée.
 */
class Sink(private val ctx: Context, val target: Target, val rate: Int, private val pcm: Pcm) {
    private class Out(val track: AudioTrack, val earpiece: Boolean, val boost: LoudnessEnhancer?)

    private val manager = ctx.getSystemService(AudioManager::class.java)
    private val outs = ArrayList<Out>()
    private var raw = ByteBuffer.allocate(0)
    private var call = false
    private var boosted = -1

    init {
        if (target == Target.EARPIECE) openCall()
        if (target != Target.EARPIECE) open(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioAttributes.USAGE_MEDIA)
        if (target == Target.EARPIECE) open(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE, AudioAttributes.USAGE_VOICE_COMMUNICATION)
        // L'écouteur en plus : tous les téléphones ne l'acceptent pas, et le reste joue quand même.
        if (target == Target.EVERYWHERE && Outputs.hasEarpiece(ctx)) runCatching { open(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE, AudioAttributes.USAGE_MEDIA) }
        check(outs.isNotEmpty())
    }

    private fun open(type: Int, usage: Int) {
        val encoding = when (pcm) { Pcm.INT16 -> AudioFormat.ENCODING_PCM_16BIT; Pcm.INT24 -> if (Build.VERSION.SDK_INT >= 31) AudioFormat.ENCODING_PCM_24BIT_PACKED else AudioFormat.ENCODING_PCM_FLOAT; Pcm.FLOAT -> AudioFormat.ENCODING_PCM_FLOAT }
        val min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO, encoding)
        val frame = real.bytes * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(usage).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(encoding).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(maxOf(min * 2, rate / 12 * frame))
            .build()
        if (track.state != AudioTrack.STATE_INITIALIZED) { track.release(); error("AudioTrack") }
        Outputs.find(ctx, type)?.let { track.preferredDevice = it }
        outs += Out(track, type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE, runCatching { LoudnessEnhancer(track.audioSessionId) }.getOrNull())
        track.play()
    }

    /** Android 9 à 11 ne savent pas écrire en 24 bits : la virgule flottante en garde toute la précision. */
    private val real: Pcm get() = if (pcm == Pcm.INT24 && Build.VERSION.SDK_INT < 31) Pcm.FLOAT else pcm

    /** L'écouteur n'est ouvert qu'aux appels : on se met dans ce mode le temps de la séance. */
    private fun openCall() {
        call = true
        runCatching {
            manager.mode = AudioManager.MODE_IN_COMMUNICATION
            if (Build.VERSION.SDK_INT >= 31) manager.availableCommunicationDevices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE }?.let { manager.setCommunicationDevice(it) }
            else @Suppress("DEPRECATION") { manager.isSpeakerphoneOn = false }
        }
    }

    /** Attend que le son ait de la place : c'est ce qui donne la cadence. @return faux quand plus aucune sortie ne répond */
    fun write(stereo: FloatArray, frames: Int): Boolean {
        val size = frames * 2 * real.bytes
        if (raw.capacity() < size) raw = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN)
        raw.clear(); real.pack(stereo, frames * 2, raw)
        val it = outs.iterator()
        while (it.hasNext()) {
            val o = it.next(); var at = 0; var ok = true
            if (real == Pcm.FLOAT) while (at < frames * 2) { val w = o.track.write(stereo, at, frames * 2 - at, AudioTrack.WRITE_BLOCKING); if (w <= 0) { ok = false; break }; at += w }
            else while (at < size) { val w = o.track.write(raw.array(), at, size - at); if (w <= 0) { ok = false; break }; at += w }
            if (!ok) { o.close(); it.remove() }
        }
        return outs.isNotEmpty()
    }

    /** Amplification ajoutée par Android, en millibels. */
    fun boost(mb: Int) { if (mb == boosted) return; boosted = mb; outs.forEach { o -> runCatching { o.boost?.setTargetGain(mb); o.boost?.enabled = mb > 0 } } }

    fun routed(): List<AudioDeviceInfo> = outs.mapNotNull { it.track.routedDevice }

    private fun Out.close() { runCatching { boost?.release() }; runCatching { track.pause(); track.flush() }; runCatching { track.release() } }

    fun close() {
        // Ce qui est déjà dans la piste a fini en silence : on le laisse sortir.
        outs.forEach { runCatching { it.track.stop() } }; outs.forEach { it.close() }; outs.clear()
        if (call) runCatching { if (Build.VERSION.SDK_INT >= 31) manager.clearCommunicationDevice(); manager.mode = AudioManager.MODE_NORMAL }
    }
}
