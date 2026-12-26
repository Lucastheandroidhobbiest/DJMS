package com.example.dj_ms.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import com.example.dj_ms.model.LocalAudioOutputInfo
import com.example.dj_ms.model.LocalOutputType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

interface AudioFader {
    val isDucked: StateFlow<Boolean>
    fun acquireDuck(reason: String)
    fun releaseDuck(reason: String)
    fun releaseAll()
}

class AudioDuckingManager(
    context: Context,
    private val onDuckStateChanged: (Boolean) -> Unit = {}
) : AudioFader {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val activeReasons = mutableSetOf<String>()
    private val lock = Any()

    private val _isDucked = MutableStateFlow(false)
    override val isDucked: StateFlow<Boolean> = _isDucked.asStateFlow()

    private val _isCrowdMuted = MutableStateFlow(false)
    val isCrowdMuted: StateFlow<Boolean> = _isCrowdMuted.asStateFlow()

    private var audioFocusRequest: AudioFocusRequest? = null
    private var preMuteVolumeFallback: Int? = null

    override fun acquireDuck(reason: String) {
        val shouldDuck: Boolean
        synchronized(lock) {
            val wasEmpty = activeReasons.isEmpty()
            activeReasons.add(reason)
            shouldDuck = wasEmpty
        }
        if (shouldDuck) {
            requestSystemDuck()
            _isDucked.value = true
            onDuckStateChanged(true)
        }
    }

    override fun releaseDuck(reason: String) {
        val shouldRestore: Boolean
        synchronized(lock) {
            activeReasons.remove(reason)
            shouldRestore = activeReasons.isEmpty() && _isDucked.value
        }
        if (shouldRestore) {
            abandonSystemDuck()
            _isDucked.value = false
            onDuckStateChanged(false)
        }
    }

    override fun releaseAll() {
        setCrowdMute(false)
        val shouldRestore: Boolean
        synchronized(lock) {
            activeReasons.clear()
            shouldRestore = _isDucked.value
        }
        if (shouldRestore) {
            abandonSystemDuck()
            _isDucked.value = false
            onDuckStateChanged(false)
        }
    }

    fun duckAudio() = acquireDuck("default")

    fun restoreAudio() = releaseDuck("default")

    /**
     * Instantaneous DJ kill-switch mute for crowd sing-along drops (e.g. Boogie Woogie "HEY!").
     * Uses Android's zero-latency STREAM_MUSIC mute so audio cuts instantly on press
     * and slams right back in at the exact previous level on release.
     */
    fun setCrowdMute(muted: Boolean) {
        if (_isCrowdMuted.value == muted) return
        _isCrowdMuted.value = muted

        if (muted) {
            val currentVol = runCatching {
                audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            }.getOrDefault(0)
            if (currentVol > 0) {
                preMuteVolumeFallback = currentVol
            }
            runCatching {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, 0)
            }
            runCatching {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
            }
        } else {
            runCatching {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
            }
            val saved = preMuteVolumeFallback
            preMuteVolumeFallback = null
            if (saved != null && saved > 0) {
                restoreDeviceMediaVolume(saved)
            }
        }
    }

    fun getDeviceVolumeFraction(): Float {
        val maxVol = runCatching {
            audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        }.getOrDefault(15).coerceAtLeast(1)
        val currentVol = runCatching {
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        }.getOrDefault(maxVol / 2)
        return (currentVol.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f)
    }

    fun setDeviceVolumeFraction(fraction: Float) {
        val maxVol = runCatching {
            audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        }.getOrDefault(15).coerceAtLeast(1)
        val target = (fraction.coerceIn(0f, 1f) * maxVol).roundToInt().coerceIn(0, maxVol)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    /**
     * Ensures media stream (STREAM_MUSIC) volume is boosted to at least [minFraction] (default 80%).
     * Essential for headsets and Bluetooth speakers so audio is never stuck at low ducked levels.
     */
    fun ensureMinimumPartyVolume(minFraction: Float = 0.80f) {
        setCrowdMute(false)
        val maxVol = runCatching {
            audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        }.getOrDefault(15).coerceAtLeast(1)
        val currentVol = runCatching {
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        }.getOrDefault(0)

        val minNotch = (minFraction.coerceIn(0.1f, 1f) * maxVol).roundToInt().coerceIn(1, maxVol)
        if (currentVol < minNotch) {
            runCatching {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, minNotch, 0)
            }
        }
    }

    /**
     * Checks if any headset or headphones (Bluetooth headset/A2DP, USB headset, 3.5mm AUX/Wired headset)
     * is currently connected to the device to protect surroundings during testing.
     */
    fun isHeadsetConnected(): Boolean {
        val outputs = runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        }.getOrNull().orEmpty()
        return outputs.any { dev ->
            dev.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                dev.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && dev.type == AudioDeviceInfo.TYPE_USB_HEADSET) ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET || dev.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
        }
    }

    /**
     * Detects the currently connected local audio output (Bluetooth speaker, USB-C/USB audio,
     * wired headset/AUX, or built-in device speaker).
     */
    fun detectLocalAudioOutput(): LocalAudioOutputInfo {
        val outputs = runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        }.getOrNull().orEmpty()

        val bluetooth = outputs.firstOrNull { dev ->
            dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (dev.type == AudioDeviceInfo.TYPE_BLE_SPEAKER || dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET))
        }
        if (bluetooth != null) {
            val name = bluetooth.productName?.toString()?.trim().orEmpty().ifBlank { "Bluetooth Headset / Speaker" }
            return LocalAudioOutputInfo(LocalOutputType.BLUETOOTH, name)
        }

        val usb = outputs.firstOrNull { dev ->
            dev.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                dev.type == AudioDeviceInfo.TYPE_USB_ACCESSORY ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && dev.type == AudioDeviceInfo.TYPE_USB_HEADSET)
        }
        if (usb != null) {
            val name = usb.productName?.toString()?.trim().orEmpty().ifBlank { "USB Headset / Audio" }
            return LocalAudioOutputInfo(LocalOutputType.USB, name)
        }

        val wired = outputs.firstOrNull { dev ->
            dev.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                dev.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                dev.type == AudioDeviceInfo.TYPE_LINE_ANALOG ||
                dev.type == AudioDeviceInfo.TYPE_AUX_LINE
        }
        if (wired != null) {
            val name = wired.productName?.toString()?.trim().orEmpty().ifBlank { "Headset / AUX Output" }
            return LocalAudioOutputInfo(LocalOutputType.WIRED_HEADSET, name)
        }

        return LocalAudioOutputInfo(LocalOutputType.PHONE_SPEAKER, "Device Speaker")
    }

    /**
     * Smoothly fades the device's media volume (STREAM_MUSIC) down one notch at a time
     * with a gentle ease-out curve so music melts naturally into silence with no abrupt cut.
     *
     * @return The original media volume index so it can be silently restored once playback is paused.
     */
    suspend fun fadeOutDeviceMedia(durationMs: Long = 3_500L): Int {
        setCrowdMute(false)
        val currentVol = runCatching {
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        }.getOrDefault(0)

        if (currentVol <= 0) return 0

        val weights = (1..currentVol).map { step -> 1.0 + (step.toDouble() / currentVol) }
        val totalWeight = weights.sum()

        for (step in 1..currentVol) {
            val nextVol = currentVol - step
            runCatching {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
            }
            val stepDelay = (durationMs * (weights[step - 1] / totalWeight))
                .toLong()
                .coerceIn(140L, 650L)
            delay(stepDelay.milliseconds)
        }
        return currentVol
    }

    fun restoreDeviceMediaVolume(savedVolume: Int) {
        if (savedVolume <= 0) return
        val maxVol = runCatching {
            audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        }.getOrDefault(savedVolume)
        runCatching {
            audioManager.setStreamVolume(
                AudioManager.STREAM_MUSIC,
                savedVolume.coerceIn(0, maxVol),
                0
            )
        }
    }

    /**
     * Smoothly fades the local device media stream (STREAM_MUSIC) to a cozy target fraction
     * (e.g. 0.30f for Dinner Hour) and returns the original volume index so it can be
     * smoothly swollen back up when party time begins.
     */
    suspend fun fadeDeviceMediaToFraction(targetFraction: Float, durationMs: Long = 1_500L): Int {
        setCrowdMute(false)
        val maxVol = runCatching {
            audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        }.getOrDefault(15).coerceAtLeast(1)
        val startVol = runCatching {
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        }.getOrDefault(maxVol / 2)

        val targetVol = (targetFraction.coerceIn(0.05f, 1f) * maxVol)
            .roundToInt()
            .coerceIn(1, maxVol)
        fadeDeviceMediaToVolume(targetVol, durationMs)
        return startVol
    }

    /**
     * Smoothly glides local device media volume (up or down) from its current notch to [targetVolume].
     */
    suspend fun fadeDeviceMediaToVolume(targetVolume: Int, durationMs: Long = 2_000L) {
        val maxVol = runCatching {
            audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        }.getOrDefault(15).coerceAtLeast(1)
        val clampedTarget = targetVolume.coerceIn(0, maxVol)
        val startVol = runCatching {
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        }.getOrDefault(clampedTarget)

        val delta = clampedTarget - startVol
        if (delta == 0) return

        val steps = kotlin.math.abs(delta)
        val direction = if (delta > 0) 1 else -1
        val stepDelay = (durationMs / steps).coerceIn(100L, 450L)

        for (step in 1..steps) {
            val nextVol = (startVol + step * direction).coerceIn(0, maxVol)
            runCatching {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
            }
            delay(stepDelay.milliseconds)
        }
    }

    /**
     * Requests exclusive audio focus briefly to pause any local media player (e.g. Spotify on-device)
     * when ending the party. Call this after [fadeOutDeviceMedia] reaches 0 so the stop is silent.
     */
    suspend fun stopExternalPlaybackFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val stopRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener { _ -> }
                .build()
            audioManager.requestAudioFocus(stopRequest)
            delay(250.milliseconds)
            audioManager.abandonAudioFocusRequest(stopRequest)
        } else {
            @Suppress("DEPRECATION")
            val listener = AudioManager.OnAudioFocusChangeListener { _ -> }
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                listener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
            delay(250.milliseconds)
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(listener)
        }
    }

    private fun requestSystemDuck() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val speechAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()

            audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(speechAttributes)
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener { _ -> }
                .build()

            audioFocusRequest?.let { audioManager.requestAudioFocus(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                { _ -> },
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            )
        }
    }

    private fun abandonSystemDuck() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let {
                audioManager.abandonAudioFocusRequest(it)
            }
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus { _ -> }
        }
    }
}
