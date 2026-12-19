package com.aegis.safety.core

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/**
 * Consent-based short audio evidence recorder (8 seconds) for Scenario 4 (Crowd Harassment).
 * Clearly gated by user consent and RECORD_AUDIO permission.
 */
class AudioEvidenceRecorder(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private var recorder: MediaRecorder? = null
    private var recordJob: Job? = null
    private var player: MediaPlayer? = null

    fun startShortCapture(
        durationSeconds: Int = 8,
        onStarted: () -> Unit,
        onFinished: (filePath: String?) -> Unit
    ) {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasPerm) {
            onFinished(null)
            return
        }
        stopCapture()
        val outFile = File(context.cacheDir, "aegis_evidence_${System.currentTimeMillis()}.m4a")

        recordJob = scope.launch(Dispatchers.IO) {
            val rec = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(context)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }
            } catch (_: Exception) {
                onFinished(null)
                return@launch
            }

            try {
                rec.setAudioSource(MediaRecorder.AudioSource.MIC)
                rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                rec.setAudioEncodingBitRate(64000)
                rec.setAudioSamplingRate(22050)
                rec.setOutputFile(outFile.absolutePath)
                rec.prepare()
                rec.start()
                recorder = rec
                onStarted()
                delay(durationSeconds * 1000L)
                stopRecorderSafely()
                onFinished(if (outFile.exists() && outFile.length() > 0) outFile.absolutePath else null)
            } catch (_: Exception) {
                stopRecorderSafely()
                onFinished(null)
            }
        }
    }

    private fun stopRecorderSafely() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
    }

    fun stopCapture() {
        recordJob?.cancel()
        recordJob = null
        stopRecorderSafely()
    }

    fun playClip(path: String, onStart: () -> Unit, onComplete: () -> Unit) {
        stopPlayback()
        runCatching {
            player = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                setOnCompletionListener {
                    stopPlayback()
                    onComplete()
                }
                start()
            }
            onStart()
        }.onFailure {
            onComplete()
        }
    }

    fun stopPlayback() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
    }

    fun release() {
        stopCapture()
        stopPlayback()
    }
}
