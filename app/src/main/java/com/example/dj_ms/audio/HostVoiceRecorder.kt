package com.example.dj_ms.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale

enum class VoiceClipCategory(val displayNameDa: String, val displayNameEn: String) {
    PARTY_INTRO("Fest-velkomst & Intro", "Party Intro Speech"),
    DINNER_INTRO("Middags-start", "Dinner Hour Intro"),
    COMMANDS_GUIDE("Kommando-vejledning", "Commands Guide"),
    MIC_SPEECH_START("Gæstetaletid Start", "Guest Mic Speech Start"),
    MIC_SPEECH_END("Gæstetaletid Slut", "Guest Mic Speech End"),
    PARTY_OUTRO("Fest-afslutning & Farvel", "Party Outro Speech")
}

class HostVoiceRecorder(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var currentRecordingFile: File? = null
    private var onPlaybackCompletionListener: (() -> Unit)? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _activeCategory = MutableStateFlow<VoiceClipCategory?>(null)
    val activeCategory: StateFlow<VoiceClipCategory?> = _activeCategory.asStateFlow()

    private val clipDir: File by lazy {
        File(context.filesDir, "voice_clips").apply { if (!exists()) mkdirs() }
    }

    fun getVoiceClipFile(category: VoiceClipCategory): File {
        return File(clipDir, "${category.name.lowercase(Locale.US)}.m4a")
    }

    fun hasVoiceClip(category: VoiceClipCategory): Boolean {
        val file = getVoiceClipFile(category)
        return file.exists() && file.length() > 0
    }

    fun deleteVoiceClip(category: VoiceClipCategory): Boolean {
        stopPlayback()
        val file = getVoiceClipFile(category)
        return if (file.exists()) file.delete() else false
    }

    fun startRecording(category: VoiceClipCategory): Boolean {
        stopPlayback()
        stopRecording()

        val file = getVoiceClipFile(category)
        currentRecordingFile = file

        var recorder: MediaRecorder? = null
        return try {
            recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioSamplingRate(44100)
            recorder.setAudioEncodingBitRate(128000)
            recorder.setOutputFile(file.absolutePath)

            recorder.prepare()
            recorder.start()

            mediaRecorder = recorder
            _isRecording.value = true
            _activeCategory.value = category
            Log.i("HostVoiceRecorder", "Started recording voice clip for ${category.name}")
            true
        } catch (e: Exception) {
            Log.e("HostVoiceRecorder", "Failed to start recording voice clip", e)
            recorder?.runCatching { release() }
            mediaRecorder = null
            _isRecording.value = false
            _activeCategory.value = null
            currentRecordingFile = null
            false
        }
    }

    fun stopRecording(): File? {
        val recorder = mediaRecorder ?: return null
        var stoppedSuccessfully = false
        return try {
            try {
                recorder.stop()
                stoppedSuccessfully = true
            } catch (e: Exception) {
                Log.e("HostVoiceRecorder", "Error stopping recording", e)
            } finally {
                recorder.release()
                mediaRecorder = null
                _isRecording.value = false
            }
            val file = currentRecordingFile
            currentRecordingFile = null
            if (stoppedSuccessfully) {
                Log.i("HostVoiceRecorder", "Stopped recording voice clip successfully")
                file
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("HostVoiceRecorder", "Error during stopRecording cleanup", e)
            mediaRecorder = null
            _isRecording.value = false
            currentRecordingFile = null
            null
        }
    }

    fun playVoiceClip(category: VoiceClipCategory, onCompletion: (() -> Unit)? = null): Boolean {
        stopPlayback()
        val file = getVoiceClipFile(category)
        if (!file.exists() || file.length() <= 0) return false

        var player: MediaPlayer? = null
        return try {
            player = MediaPlayer()
            val speechAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            player.setAudioAttributes(speechAttrs)
            player.setDataSource(file.absolutePath)
            player.prepare()
            player.setOnCompletionListener {
                val listener = onPlaybackCompletionListener
                onPlaybackCompletionListener = null
                _isPlaying.value = false
                if (!_isRecording.value) {
                    _activeCategory.value = null
                }
                player.release()
                mediaPlayer = null
                listener?.invoke()
            }
            player.start()
            mediaPlayer = player
            onPlaybackCompletionListener = onCompletion
            _isPlaying.value = true
            _activeCategory.value = category
            Log.i("HostVoiceRecorder", "Playing voice clip for ${category.name}")
            true
        } catch (e: Exception) {
            Log.e("HostVoiceRecorder", "Failed to play voice clip", e)
            player?.runCatching { release() }
            stopPlayback()
            false
        }
    }

    fun stopPlayback() {
        val listener = onPlaybackCompletionListener
        onPlaybackCompletionListener = null
        mediaPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
        mediaPlayer = null
        _isPlaying.value = false
        if (!_isRecording.value) {
            _activeCategory.value = null
        }
        listener?.invoke()
    }
}
