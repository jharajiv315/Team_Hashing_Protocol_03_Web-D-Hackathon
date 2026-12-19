package com.aegis.safety.core

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * On-device multi-modal distress verification engine:
 * 1. Real Accelerometer (SensorManager) detecting 3x intentional shakes vs single casual drop.
 * 2. Real Microphone RMS amplitude (AudioRecord) measuring ambient distress sound.
 * 3. Hindi/English Voice Keyword detector ("Bachao", "Madad", "Help", "Aegis") with acoustic shout fallback.
 */
class SensorFusionEngine(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onTelemetry: (gForce: Float, audioDb: Float, confidence: Int) -> Unit,
    private val onDistressVerified: (reason: String, confidence: Int) -> Unit,
    private val onFalseAlarmSuppressed: (reason: String) -> Unit,
    private val onKeywordDetected: (keyword: String) -> Unit,
    private val onVoiceStatus: (status: String, stillListening: Boolean) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var motionRunning = false
    private var audioJob: Job? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var voiceRequestedActive = false
    private var loudAudioStreak = 0

    private val shakeTimestamps = ArrayDeque<Long>()
    private var lastSpikeMs = 0L
    private var lastTriggerMs = 0L
    private var currentGForce = 1.0f
    private var currentAudioLevel = 0.10f
    private var lastDropWarningMs = 0L

    private val distressKeywords = listOf(
        "bachao", "bachaao", "bacha", "madad", "help", "chhodo", "chodo", "aegis", "emergency", "save"
    )

    fun startMotionMonitoring() {
        if (motionRunning || accelerometer == null) return
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI)
        motionRunning = true
    }

    fun stopMotionMonitoring() {
        if (!motionRunning) return
        sensorManager.unregisterListener(this)
        motionRunning = false
    }

    fun startAudioMonitoring() {
        if (audioJob != null) return
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasPerm) return

        audioJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 16000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) return@launch

            val recorder = try {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
            } catch (_: SecurityException) {
                return@launch
            } catch (_: Exception) {
                return@launch
            }

            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                return@launch
            }

            val buffer = ShortArray(minBuf / 2)
            try {
                recorder.startRecording()
                while (isActive) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        var sumSq = 0.0
                        for (i in 0 until read) {
                            val s = buffer[i].toDouble()
                            sumSq += s * s
                        }
                        val rms = sqrt(sumSq / read)
                        val normalized = (rms / 7500.0).toFloat().coerceIn(0.05f, 1.0f)
                        currentAudioLevel = currentAudioLevel * 0.55f + normalized * 0.45f

                        // Acoustic shout backup if voice mode is armed and user shouts loudly ("BACHAO!")
                        if (voiceRequestedActive && currentAudioLevel > 0.62f) {
                            loudAudioStreak++
                            if (loudAudioStreak >= 3) {
                                loudAudioStreak = 0
                                val now = System.currentTimeMillis()
                                if (now - lastTriggerMs > 4500L) {
                                    lastTriggerMs = now
                                    voiceRequestedActive = false
                                    onKeywordDetected("loud_shout")
                                    onVoiceStatus("Loud distress sound verified!", false)
                                    onDistressVerified("Voice / Loud Distress Shout Detected", 90)
                                }
                            }
                        } else {
                            loudAudioStreak = 0
                        }

                        val conf = computeFusionScore(currentGForce, currentAudioLevel, shakeTimestamps.size)
                        onTelemetry(currentGForce, currentAudioLevel, conf)
                    }
                    delay(140)
                }
            } catch (_: Exception) {
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
            }
        }
    }

    fun stopAudioMonitoring() {
        audioJob?.cancel()
        audioJob = null
    }

    fun startVoiceKeywordListening() {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasPerm) {
            voiceRequestedActive = false
            onVoiceStatus("Microphone permission required for voice trigger.", false)
            return
        }
        voiceRequestedActive = true
        loudAudioStreak = 0

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onVoiceStatus("Speech service unavailable — Acoustic Shout Backup Armed (speak loudly: \"Bachao!\")", true)
            return
        }

        onVoiceStatus("Listening (Hindi & English): Say \"Bachao\", \"Madad\", or \"Help\"...", true)
        launchRecognizerSession()
    }

    private fun launchRecognizerSession() {
        if (!voiceRequestedActive) return
        scope.launch(Dispatchers.Main) {
            runCatching {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            onVoiceStatus("Mic ready — say \"Bachao\" or \"Help\" now", true)
                        }
                        override fun onBeginningOfSpeech() {}
                        override fun onRmsChanged(rmsdB: Float) {
                            val norm = ((rmsdB + 2f) / 11f).coerceIn(0.08f, 1f)
                            currentAudioLevel = norm
                        }
                        override fun onBufferReceived(buffer: ByteArray?) {}
                        override fun onEndOfSpeech() {}
                        override fun onError(error: Int) {
                            if (!voiceRequestedActive) return
                            if (error == SpeechRecognizer.ERROR_NO_MATCH ||
                                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                            ) {
                                // Keep listening continuously while armed
                                scope.launch {
                                    delay(350)
                                    launchRecognizerSession()
                                }
                            } else {
                                onVoiceStatus("Acoustic Shout Mode active (speak loudly \"Bachao!\")", true)
                            }
                        }
                        override fun onResults(results: Bundle?) {
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                            val matched = checkKeywords(matches)
                            if (!matched && voiceRequestedActive) {
                                if (matches.isNotEmpty()) {
                                    onVoiceStatus("Heard \"${matches.first()}\" — still listening...", true)
                                }
                                scope.launch {
                                    delay(250)
                                    launchRecognizerSession()
                                }
                            }
                        }
                        override fun onPartialResults(partialResults: Bundle?) {
                            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                            if (matches.isNotEmpty()) {
                                onVoiceStatus("Hearing: \"${matches.first()}\"", true)
                            }
                            checkKeywords(matches)
                        }
                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
                    putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                }
                speechRecognizer?.startListening(intent)
            }.onFailure {
                onVoiceStatus("Acoustic Shout Mode active (speak loudly \"Bachao!\")", true)
            }
        }
    }

    fun stopVoiceKeywordListening() {
        voiceRequestedActive = false
        loudAudioStreak = 0
        onVoiceStatus("Tap Voice Trigger & say \"Bachao\" or \"Help\"", false)
        scope.launch(Dispatchers.Main) {
            runCatching {
                speechRecognizer?.stopListening()
                speechRecognizer?.destroy()
                speechRecognizer = null
            }
        }
    }

    private fun checkKeywords(phrases: List<String>): Boolean {
        val joined = phrases.joinToString(" ").lowercase()
        val hit = distressKeywords.firstOrNull { joined.contains(it) }
        if (hit != null) {
            val now = System.currentTimeMillis()
            if (now - lastTriggerMs > 4000) {
                lastTriggerMs = now
                voiceRequestedActive = false
                onKeywordDetected(hit)
                onVoiceStatus("Matched keyword: \"$hit\" ✓", false)
                onDistressVerified("Voice Keyword \"$hit\" Detected", 93)
                return true
            }
        }
        return false
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val g = sqrt((x * x + y * y + z * z).toDouble()).toFloat() / SensorManager.GRAVITY_EARTH
        currentGForce = g

        val now = System.currentTimeMillis()
        while (shakeTimestamps.isNotEmpty() && now - shakeTimestamps.first() > 2600L) {
            shakeTimestamps.removeFirst()
        }

        if (abs(g - 1.0f) > 1.15f && now - lastSpikeMs > 260L) {
            lastSpikeMs = now
            shakeTimestamps.addLast(now)

            if (shakeTimestamps.size >= 3 && now - lastTriggerMs > 4500L) {
                lastTriggerMs = now
                val conf = computeFusionScore(g, currentAudioLevel, shakeTimestamps.size).coerceAtLeast(88)
                shakeTimestamps.clear()
                onDistressVerified("3x Discreet Shake (${String.format("%.1f", g)}G)", conf)
            } else if (shakeTimestamps.size == 1 && currentAudioLevel < 0.30f && now - lastDropWarningMs > 4000L) {
                lastDropWarningMs = now
                scope.launch {
                    delay(2700L)
                    if (shakeTimestamps.size <= 1 && now > lastTriggerMs) {
                        onFalseAlarmSuppressed("Single bump (${String.format("%.1f", g)}G) with low audio — suppressed")
                    }
                }
            }
        }

        val conf = computeFusionScore(g, currentAudioLevel, shakeTimestamps.size)
        onTelemetry(g, currentAudioLevel, conf)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun computeFusionScore(gForce: Float, audio: Float, shakeCount: Int): Int {
        val motionPart = ((abs(gForce - 1.0f) / 2.0f) * 45f).coerceIn(0f, 45f)
        val patternPart = (shakeCount * 16f).coerceIn(0f, 35f)
        val audioPart = (audio * 35f).coerceIn(0f, 35f)
        return (motionPart + patternPart + audioPart).toInt().coerceIn(0, 100)
    }

    fun release() {
        stopMotionMonitoring()
        stopAudioMonitoring()
        stopVoiceKeywordListening()
    }
}
