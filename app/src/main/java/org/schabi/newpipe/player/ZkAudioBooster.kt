package org.schabi.newpipe.player

import android.media.audiofx.BassBoost
import android.media.audiofx.LoudnessEnhancer
import android.util.Log

/**
 * Hardware-backed audio booster using Android's LoudnessEnhancer + BassBoost
 * for >100% volume (up to 200%) and richer headphone bass response.
 */
object ZkAudioBooster {
    private const val TAG = "ZkAudioBooster"
    private var enhancer: LoudnessEnhancer? = null
    private var bassBoost: BassBoost? = null
    private var lastSessionId: Int = -1
    var currentVolumePercent: Int = 100
        private set

    @JvmStatic
    fun applyBoost(audioSessionId: Int, volumePercent: Int = currentVolumePercent) {
        currentVolumePercent = volumePercent.coerceIn(100, 200)
        if (audioSessionId <= 0) return
        try {
            if (enhancer == null || lastSessionId != audioSessionId) {
                enhancer?.release()
                bassBoost?.release()
                enhancer = LoudnessEnhancer(audioSessionId)
                bassBoost = BassBoost(0, audioSessionId).apply {
                    if (strengthSupported) {
                        setStrength(450.toShort())
                    }
                    enabled = true
                }
                lastSessionId = audioSessionId
            }
            val gainMb = ((currentVolumePercent - 100) * 15).coerceIn(0, 1500)
            enhancer?.setTargetGain(gainMb)
            enhancer?.enabled = gainMb > 0
        } catch (e: Exception) {
            Log.w(TAG, "AudioFX not supported on this device", e)
        }
    }

    @JvmStatic
    fun release() {
        try {
            enhancer?.release()
            bassBoost?.release()
        } catch (_: Exception) {
        } finally {
            enhancer = null
            bassBoost = null
            lastSessionId = -1
        }
    }
}
