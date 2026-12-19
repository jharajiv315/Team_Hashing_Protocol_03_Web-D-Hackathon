package com.aegis.safety.core

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AegisViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val vault = VaultCrypto(appContext)
    private val locationTracker = LocationAndBatteryTracker(appContext)
    private val backend = BackendSyncClient()
    private val audioEvidence = AudioEvidenceRecorder(appContext, viewModelScope)

    private val _uiState = MutableStateFlow(
        run {
            val profile = vault.loadUserProfile()
            AegisUiState(
                userName = profile.getOrElse(0) { "Priya" },
                userPhone = profile.getOrElse(1) { "" },
                safePin = profile.getOrElse(2) { "1234" },
                duressPin = profile.getOrElse(3) { "9999" },
                consent = vault.loadConsent(),
                contacts = vault.loadContacts(),
                medicalNotes = vault.loadMedicalNotes(),
                serverHostIp = vault.loadServerHost(),
                batteryPct = locationTracker.readBatteryPct()
            )
        }
    )
    val uiState: StateFlow<AegisUiState> = _uiState.asStateFlow()

    private val sensorEngine = SensorFusionEngine(
        context = appContext,
        scope = viewModelScope,
        onTelemetry = { g, audioDb, conf ->
            _uiState.update { state ->
                val updatedHistory = (state.motionHistory.drop(1) + g.coerceIn(0.4f, 4.0f))
                state.copy(
                    motionGForce = g,
                    motionHistory = updatedHistory,
                    audioDbLevel = audioDb,
                    threatConfidence = if (state.alertStatus == AlertStatus.IDLE) conf else state.threatConfidence
                )
            }
        },
        onDistressVerified = { reason, conf ->
            triggerCountdown(reason, conf)
        },
        onFalseAlarmSuppressed = { reason ->
            _uiState.update { state ->
                if (state.alertStatus != AlertStatus.IDLE) state
                else state.copy(
                    falseAlarmSuppressedCount = state.falseAlarmSuppressedCount + 1,
                    sensorSheetStatus = "✓ $reason",
                    triggerReason = reason,
                    logs = prependLog(state.logs, "False Alarm Suppressed", reason, "INFO")
                )
            }
        },
        onKeywordDetected = { kw ->
            _uiState.update { it.copy(lastDetectedKeyword = kw) }
        },
        onVoiceStatus = { status, stillListening ->
            _uiState.update {
                it.copy(
                    voiceListeningActive = stillListening,
                    voiceStatusText = status,
                    sensorSheetStatus = status
                )
            }
        }
    )

    private var countdownJob: Job? = null
    private var locationLoopJob: Job? = null
    private var backupEscalationJob: Job? = null
    private var journeyJob: Job? = null
    private var incomingPollJob: Job? = null
    private val seenRelayIds = mutableSetOf<String>()
    private var trailStep = 0

    init {
        if (_uiState.value.consent.consentAccepted) {
            activateSensors()
            startIncomingAlertListener()
        }
        addLog("AEGIS Initialized", "Encrypted AES-256-GCM Vault loaded. Instant relay ready.", "INFO")
    }

    private fun startIncomingAlertListener() {
        incomingPollJob?.cancel()
        val myPhone = _uiState.value.userPhone
        if (RemoteAlertRelay.topicForPhone(myPhone) == null) return
        incomingPollJob = viewModelScope.launch {
            while (isActive) {
                val incoming = RemoteAlertRelay.pollIncomingAlerts(myPhone, seenRelayIds)
                incoming.forEach { alert ->
                    AegisNotificationHelper.showIncomingFriendAlertNotification(
                        context = appContext,
                        title = alert.title,
                        message = alert.message,
                        mapUrl = alert.mapUrl
                    )
                    _uiState.update {
                        it.copy(
                            incomingFriendAlert = alert,
                            logs = prependLog(it.logs, "INCOMING FRIEND SOS", alert.message, "CRITICAL")
                        )
                    }
                }
                delay(2500L)
            }
        }
    }

    fun completeGuidedSetup(
        allowLoc: Boolean,
        allowMotion: Boolean,
        allowMic: Boolean,
        allowEvidence: Boolean,
        userName: String,
        userPhone: String,
        safePin: String,
        duressPin: String,
        medicalNotes: MedicalNotes
    ) {
        val cleanName = userName.trim().ifBlank { "Priya" }
        val cleanPhone = userPhone.trim()
        val cleanSafe = safePin.filter { it.isDigit() }.take(4).ifBlank { "1234" }.padEnd(4, '0')
        val cleanDuress = duressPin.filter { it.isDigit() }.take(4).ifBlank { "9999" }.padEnd(4, '9')

        val updatedConsent = ConsentSettings(
            consentAccepted = true,
            allowLocation = allowLoc,
            allowMotionSensors = allowMotion,
            allowMicrophone = allowMic,
            allowEvidenceAudio = allowEvidence,
            allowVoiceKeyword = false
        )
        vault.saveConsent(updatedConsent)
        vault.saveUserProfile(cleanName, cleanPhone, cleanSafe, cleanDuress)
        vault.saveMedicalNotes(medicalNotes)

        _uiState.update {
            it.copy(
                consent = updatedConsent,
                userName = cleanName,
                userPhone = cleanPhone,
                safePin = cleanSafe,
                duressPin = cleanDuress,
                medicalNotes = medicalNotes
            )
        }
        activateSensors()
        startIncomingAlertListener()
        addLog("Setup Complete", "Profile ($cleanName), PINs, Contacts & Vault configured.", "SAFE")
    }

    fun activateSensors() {
        val c = _uiState.value.consent
        if (c.allowMotionSensors) sensorEngine.startMotionMonitoring()
        if (c.allowMicrophone) sensorEngine.startAudioMonitoring()
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun setCircleGuardianMode(showGuardian: Boolean) {
        _uiState.update { it.copy(circleShowGuardianView = showGuardian) }
    }

    fun setShowSensorSheet(show: Boolean) {
        _uiState.update { it.copy(showSensorSheet = show) }
    }

    fun setShowPinSheet(show: Boolean) {
        _uiState.update { it.copy(showPinSheet = show, pinInput = "", pinFeedback = "") }
    }

    fun sendSosNow() {
        fireSosAlert(isDuress = false)
    }

    fun extendJourneyMinutes(minutes: Int) {
        val addSecs = minutes * 60
        _uiState.update { state ->
            val newRem = state.journeyRemainingSeconds + addSecs
            val newTotal = (state.journeyTotalSeconds + addSecs).coerceAtLeast(newRem)
            val etaMs = System.currentTimeMillis() + newRem * 1000L
            val newEta = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(etaMs))
            state.copy(
                journeyRemainingSeconds = newRem,
                journeyTotalSeconds = newTotal,
                journeyEtaLabel = newEta,
                journeyStatusText = "Trip Active → ${state.journeyDestination} (ETA $newEta)",
                logs = prependLog(state.logs, "ETA Extended (+$minutes min)", "New ETA: $newEta", "INFO")
            )
        }
    }

    fun updateUserProfile(name: String, phone: String) {
        val cleanName = name.trim().ifBlank { _uiState.value.userName }
        val cleanPhone = phone.trim()
        vault.saveUserProfile(cleanName, cleanPhone, _uiState.value.safePin, _uiState.value.duressPin)
        _uiState.update { it.copy(userName = cleanName, userPhone = cleanPhone) }
        startIncomingAlertListener()
    }

    fun updatePins(newSafePin: String, newDuressPin: String) {
        val s = newSafePin.filter { it.isDigit() }
        val d = newDuressPin.filter { it.isDigit() }
        if (s.length == 4 && d.length == 4 && s != d) {
            vault.saveUserProfile(_uiState.value.userName, _uiState.value.userPhone, s, d)
            _uiState.update { it.copy(safePin = s, duressPin = d) }
        }
    }

    fun toggleVoiceKeyword() {
        val current = _uiState.value.voiceListeningActive
        if (current) {
            sensorEngine.stopVoiceKeywordListening()
        } else {
            addLog("Voice Trigger Armed", "Listening for \"Bachao\", \"Madad\", \"Help\"", "INFO")
            sensorEngine.startVoiceKeywordListening()
        }
    }

    fun simulateCasualDropFalseAlarm() {
        if (_uiState.value.alertStatus != AlertStatus.IDLE) return
        val msg = "✓ Casual phone drop (2.55G, low audio 12%) suppressed — Score 31%, no SOS fired!"
        _uiState.update { state ->
            val spikedHistory = (state.motionHistory.drop(3) + listOf(2.55f, 1.85f, 1.05f))
            state.copy(
                motionGForce = 2.55f,
                motionHistory = spikedHistory,
                audioDbLevel = 0.12f,
                threatConfidence = 31,
                falseAlarmSuppressedCount = state.falseAlarmSuppressedCount + 1,
                sensorSheetStatus = msg,
                triggerReason = "False Alarm Suppressed (31%)",
                logs = prependLog(
                    state.logs,
                    "False Alarm Suppressed (31%)",
                    "Single impact spike without sustained shake or distress audio.",
                    "INFO"
                )
            )
        }
    }

    fun simulateDistressTrigger(customReason: String? = null) {
        val reason = customReason ?: "3x Shake Motion Trigger Verified"
        triggerCountdown(reason, 91)
    }

    fun triggerCountdown(reason: String, confidence: Int) {
        val currentStatus = _uiState.value.alertStatus
        if (currentStatus == AlertStatus.COUNTDOWN ||
            currentStatus == AlertStatus.SOS_ACTIVE ||
            currentStatus == AlertStatus.DURESS_COERCED
        ) return

        vibrateSubtlePulse()
        countdownJob?.cancel()

        _uiState.update {
            it.copy(
                alertStatus = AlertStatus.COUNTDOWN,
                triggerReason = reason,
                threatConfidence = confidence,
                countdownSeconds = 5,
                countdownTotalSeconds = 5,
                showPinSheet = false,
                pinInput = "",
                pinFeedback = "",
                disguiseFakeCancelledBanner = false,
                logs = prependLog(it.logs, "Possible Distress ($confidence%)", "$reason — 5s silent countdown started", "WARN")
            )
        }

        countdownJob = viewModelScope.launch {
            for (sec in 4 downTo 0) {
                delay(1000L)
                if (_uiState.value.alertStatus != AlertStatus.COUNTDOWN) return@launch
                if (sec > 0) {
                    vibrateSubtlePulse()
                    _uiState.update { it.copy(countdownSeconds = sec) }
                } else {
                    fireSosAlert(isDuress = false)
                }
            }
        }
    }

    fun appendPinDigit(digit: String) {
        val current = _uiState.value.pinInput
        if (current.length >= 4) return
        val next = current + digit
        _uiState.update { it.copy(pinInput = next, pinFeedback = "") }
        if (next.length == 4) {
            submitPin(next)
        }
    }

    fun backspacePin() {
        _uiState.update { it.copy(pinInput = it.pinInput.dropLast(1), pinFeedback = "") }
    }

    private fun submitPin(pin: String) {
        val state = _uiState.value
        when (pin) {
            state.safePin -> cancelAlertGeniunely()
            state.duressPin -> triggerDuressFakeCancel()
            else -> _uiState.update {
                it.copy(pinInput = "", pinFeedback = "Wrong PIN (Safe: ${state.safePin} • Duress: ${state.duressPin})")
            }
        }
    }

    fun cancelAlertGeniunely() {
        countdownJob?.cancel()
        locationLoopJob?.cancel()
        backupEscalationJob?.cancel()
        audioEvidence.stopCapture()

        val activeId = _uiState.value.alertId
        if (activeId.isNotEmpty()) {
            viewModelScope.launch { backend.postResolve(_uiState.value.serverHostIp, activeId, "CANCELLED") }
        }

        _uiState.update {
            it.copy(
                alertStatus = AlertStatus.CANCELLED,
                showPinSheet = false,
                pinInput = "",
                pinFeedback = "",
                disguiseMode = false,
                isRecordingEvidence = false,
                logs = prependLog(it.logs, "Alert Cancelled (Safe PIN 1234)", "False alarm safely dismissed by user.", "SAFE")
            )
        }
        viewModelScope.launch {
            delay(1800L)
            if (_uiState.value.alertStatus == AlertStatus.CANCELLED) {
                _uiState.update {
                    it.copy(
                        alertStatus = AlertStatus.IDLE,
                        triggerReason = "Shake 3 times to trigger SOS",
                        threatConfidence = 0
                    )
                }
            }
        }
    }

    private fun triggerDuressFakeCancel() {
        countdownJob?.cancel()
        _uiState.update {
            it.copy(
                showPinSheet = false,
                pinInput = "",
                disguiseMode = true,
                disguiseFakeCancelledBanner = true
            )
        }
        fireSosAlert(isDuress = true)
    }

    fun toggleDisguiseMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                disguiseMode = enabled,
                disguiseFakeCancelledBanner = false
            )
        }
    }

    fun triggerSilentSosFromCalculator() {
        _uiState.update { it.copy(disguiseFakeCancelledBanner = true) }
        fireSosAlert(isDuress = true)
    }

    private fun fireSosAlert(isDuress: Boolean) {
        countdownJob?.cancel()
        trailStep = 0
        val newAlertId = "AEG-" + (System.currentTimeMillis() % 100000).toString().padStart(5, '0')
        val firstPoint = locationTracker.capturePoint(trailStep++)
        val stateSnap = _uiState.value
        val newStatus = if (isDuress) AlertStatus.DURESS_COERCED else AlertStatus.SOS_ACTIVE
        val reason = if (isDuress) {
            "DURESS PIN (9999) ENTERED — Coerced fake-cancel detected"
        } else {
            stateSnap.triggerReason
        }

        val primary = stateSnap.contacts.firstOrNull { it.role == ContactRole.PRIMARY }
            ?: stateSnap.contacts.firstOrNull()
        val trackUrl = "http://${stateSnap.serverHostIp}:3001/track/$newAlertId"
        val mapsUrl = "https://maps.google.com/?q=${String.format(Locale.US, "%.5f,%.5f", firstPoint.lat, firstPoint.lng)}"
        val med = stateSnap.medicalNotes

        val smsPayload = buildString {
            append("${stateSnap.userName} is not safe! ")
            if (isDuress) append("(DURESS) ")
            append("Location: $mapsUrl ")
            append("| Bat:${firstPoint.batteryPct}% ")
            append("| Blood:${med.bloodGroup}, Allergy:${med.allergies}")
        }

        val realTarget = SmsDispatcher.firstRealContact(stateSnap.contacts)
        val recipientLabel = realTarget?.name ?: primary?.name ?: "Trusted Contact"

        // Discreet confirmation notification on sender's phone: "Alert sent to <Name>"
        AegisNotificationHelper.showPrototypeAlertNotification(
            context = appContext,
            recipientName = recipientLabel,
            isDuress = isDuress
        )

        // Try automatic background carrier SMS if this is the USB Auto-SMS build with SEND_SMS granted
        val autoSmsAttempted = SmsDispatcher.tryAutoSendSmsIfPermitted(
            context = appContext,
            contacts = stateSnap.contacts,
            message = smsPayload
        ) { contactName, phone, result, success ->
            val label = if (phone.isNotBlank()) "$contactName ($phone): $result" else result
            _uiState.update { st ->
                st.copy(
                    smsDeliveryStatus = label,
                    logs = prependLog(st.logs, if (success) "Auto-SMS Sent" else "SMS Status", label, if (success) "SAFE" else "WARN")
                )
            }
        }

        val dispatchNote = when {
            autoSmsAttempted -> "Auto-sending SMS in background to ${realTarget?.name ?: "contacts"}..."
            realTarget != null -> "Play-Safe Mode: Notification & War-Room active. Tap WhatsApp or SMS below for ${realTarget.name}."
            else -> "Add your friend's real phone number in Safety Circle (+ Add Number)."
        }

        _uiState.update {
            it.copy(
                smsDeliveryStatus = dispatchNote,
                activeTab = if (isDuress) it.activeTab else AppTab.CIRCLE,
                circleShowGuardianView = true
            )
        }

        _uiState.update {
            it.copy(
                alertStatus = newStatus,
                alertId = newAlertId,
                triggerReason = reason,
                showPinSheet = false,
                circleShowGuardianView = true,
                locationTrail = listOf(firstPoint),
                batteryPct = firstPoint.batteryPct,
                simulatedSmsText = smsPayload,
                trackingUrl = trackUrl,
                backupEscalationSeconds = 10,
                respondingGuardianName = null,
                logs = prependLog(
                    it.logs,
                    if (isDuress) "SILENT DURESS SOS FIRED" else "SOS ALERT DISPATCHED",
                    "Notified ${primary?.name ?: "Primary Guardian"} + Safety Circle. 10s Backup Escalation armed.",
                    "CRITICAL"
                )
            )
        }

        // Sync initial alert to optional Node backend AND instant HTTPS Relay (ntfy.sh) for friend's phone!
        viewModelScope.launch {
            val (relayCount, relayNames) = RemoteAlertRelay.publishAlertToContacts(
                contacts = stateSnap.contacts,
                senderName = stateSnap.userName,
                message = smsPayload,
                mapUrl = mapsUrl,
                isDuress = isDuress
            )
            if (relayCount > 0) {
                val namesStr = relayNames.joinToString(", ")
                _uiState.update {
                    it.copy(
                        smsDeliveryStatus = "Instant Alert Sent to $namesStr ✓",
                        logs = prependLog(it.logs, "Instant Alert Delivered", "Sent live push notification to $namesStr", "SAFE")
                    )
                }
            }

            val ok = backend.postAlert(
                hostIp = stateSnap.serverHostIp,
                alertId = newAlertId,
                userName = stateSnap.userName,
                status = newStatus,
                reason = reason,
                scenario = stateSnap.selectedScenario,
                point = firstPoint,
                medical = med,
                contacts = stateSnap.contacts
            )
            _uiState.update {
                it.copy(
                    backendSyncStatus = if (ok) "Synced Live to War-Room ($trackUrl)" else if (relayCount > 0) "Instant HTTPS Relay Active ✓" else "Local Mode",
                    offlineQueueCount = if (ok || relayCount > 0) 0 else it.offlineQueueCount + 1
                )
            }
        }

        // Consent-based 8s audio evidence clip
        if (stateSnap.consent.allowEvidenceAudio) {
            audioEvidence.startShortCapture(
                durationSeconds = 8,
                onStarted = {
                    _uiState.update { it.copy(isRecordingEvidence = true) }
                },
                onFinished = { path ->
                    _uiState.update {
                        it.copy(
                            isRecordingEvidence = false,
                            audioClipPath = path,
                            logs = if (path != null) {
                                prependLog(it.logs, "Audio Evidence Saved", "8-sec consent audio clip attached to Guardian brief.", "WARN")
                            } else it.logs
                        )
                    }
                }
            )
        }

        // Live 10-second GPS breadcrumb updates
        locationLoopJob?.cancel()
        locationLoopJob = viewModelScope.launch {
            while (isActive) {
                delay(10_000L)
                val status = _uiState.value.alertStatus
                if (status != AlertStatus.SOS_ACTIVE &&
                    status != AlertStatus.DURESS_COERCED &&
                    status != AlertStatus.BACKUP_ESCALATED &&
                    status != AlertStatus.RESPONDED
                ) break

                val nextPt = locationTracker.capturePoint(trailStep++)
                _uiState.update {
                    it.copy(
                        locationTrail = (it.locationTrail + nextPt).takeLast(12),
                        batteryPct = nextPt.batteryPct,
                        logs = prependLog(it.logs, "Live GPS Update", "${nextPt.label} (Battery ${nextPt.batteryPct}%)", "INFO")
                    )
                }
                backend.postLocation(_uiState.value.serverHostIp, newAlertId, nextPt)
            }
        }

        // 10-Second Backup Guardian Auto-Escalation (Teammate PDF requirement!)
        backupEscalationJob?.cancel()
        backupEscalationJob = viewModelScope.launch {
            for (sec in 9 downTo 0) {
                delay(1000L)
                val st = _uiState.value.alertStatus
                if (st != AlertStatus.SOS_ACTIVE && st != AlertStatus.DURESS_COERCED) return@launch
                _uiState.update { it.copy(backupEscalationSeconds = sec) }
                if (sec == 0) {
                    val backup = _uiState.value.contacts.firstOrNull { it.role == ContactRole.BACKUP }
                        ?: _uiState.value.contacts.getOrNull(1)
                    _uiState.update {
                        it.copy(
                            alertStatus = AlertStatus.BACKUP_ESCALATED,
                            logs = prependLog(
                                it.logs,
                                "BACKUP GUARDIAN ESCALATED (10s SLA)",
                                "Primary did not acknowledge in 10s → Alert escalated to ${backup?.name ?: "Backup Guardian"}!",
                                "CRITICAL"
                            )
                        )
                    }
                }
            }
        }
    }

    fun acknowledgeAsGuardian(guardianName: String) {
        backupEscalationJob?.cancel()
        val id = _uiState.value.alertId
        if (id.isNotEmpty()) {
            viewModelScope.launch { backend.postAck(_uiState.value.serverHostIp, id, guardianName) }
        }
        _uiState.update {
            it.copy(
                alertStatus = AlertStatus.RESPONDED,
                respondingGuardianName = guardianName,
                logs = prependLog(
                    it.logs,
                    "Responder Acknowledged",
                    "$guardianName tapped 'I am responding'. Note: Response ≠ Safety Confirmed.",
                    "WARN"
                )
            )
        }
    }

    fun confirmSafetyResolved() {
        countdownJob?.cancel()
        locationLoopJob?.cancel()
        backupEscalationJob?.cancel()
        audioEvidence.stopCapture()
        val id = _uiState.value.alertId
        if (id.isNotEmpty()) {
            viewModelScope.launch { backend.postResolve(_uiState.value.serverHostIp, id, "SAFETY_CONFIRMED") }
        }
        _uiState.update {
            it.copy(
                alertStatus = AlertStatus.SAFETY_CONFIRMED,
                disguiseMode = false,
                disguiseFakeCancelledBanner = false,
                isRecordingEvidence = false,
                logs = prependLog(it.logs, "Safety Confirmed", "Victim explicitly confirmed safety. Emergency closed.", "SAFE")
            )
        }
    }

    fun resetToIdle() {
        countdownJob?.cancel()
        locationLoopJob?.cancel()
        backupEscalationJob?.cancel()
        audioEvidence.stopCapture()
        _uiState.update {
            it.copy(
                alertStatus = AlertStatus.IDLE,
                alertId = "",
                triggerReason = "Ready — Motion & Sound Sensors Standby",
                threatConfidence = 0,
                disguiseMode = false,
                disguiseFakeCancelledBanner = false,
                respondingGuardianName = null,
                isRecordingEvidence = false
            )
        }
    }

    // Journey Check-In (Scenarios 1, 2, 3)
    fun startJourney(destination: String, etaMinutes: Int, demoSecondsOverride: Int? = null) {
        journeyJob?.cancel()
        val totalSecs = demoSecondsOverride ?: (etaMinutes * 60)
        val etaLabel = if (demoSecondsOverride != null) {
            "Demo ${demoSecondsOverride}s ETA"
        } else {
            val cal = System.currentTimeMillis() + totalSecs * 1000L
            SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(cal))
        }

        _uiState.update {
            it.copy(
                journeyActive = true,
                journeyDestination = destination,
                journeyEtaLabel = etaLabel,
                journeyTotalSeconds = totalSecs,
                journeyRemainingSeconds = totalSecs,
                journeyStatusText = "Trip Active → $destination (ETA $etaLabel)",
                logs = prependLog(it.logs, "Journey Started", "Destination: $destination • ETA $etaLabel", "INFO")
            )
        }

        journeyJob = viewModelScope.launch {
            var rem = totalSecs
            while (rem > 0 && isActive) {
                delay(1000L)
                rem--
                _uiState.update { it.copy(journeyRemainingSeconds = rem) }
            }
            if (isActive && _uiState.value.journeyActive) {
                _uiState.update {
                    it.copy(
                        journeyActive = false,
                        journeyStatusText = "ETA Missed! Auto-verification triggered"
                    )
                }
                triggerCountdown("Missed Journey Check-In ($destination ETA exceeded)", 88)
            }
        }
    }

    fun markReachedSafely() {
        journeyJob?.cancel()
        val dest = _uiState.value.journeyDestination
        _uiState.update {
            it.copy(
                journeyActive = false,
                journeyRemainingSeconds = 0,
                journeyStatusText = "Arrived Safely at $dest ✓",
                logs = prependLog(it.logs, "Safe Arrival Confirmed", "User tapped 'Reached Safely' for $dest.", "SAFE")
            )
        }
    }

    // Safety Circle & Medical Vault CRUD (blocks real emergency numbers like 112/911)
    fun addOrUpdateContact(name: String, relation: String, phone: String, role: ContactRole): String? {
        val cleanName = name.trim()
        val cleanPhone = phone.trim()
        if (cleanName.isBlank() || cleanPhone.isBlank()) return "Enter both name and phone number."
        val digits = cleanPhone.filter { it.isDigit() }
        if (digits in setOf("112", "100", "101", "102", "108", "911", "999", "1091", "181")) {
            return "Demo safety rule: official emergency numbers (e.g. 112) cannot be added. Use a consenting test number."
        }
        val newContact = TrustedContact(
            id = "c_${System.currentTimeMillis()}",
            name = cleanName,
            relation = relation.ifBlank { "Trusted Contact" }.trim(),
            phone = cleanPhone,
            role = role
        )
        val updated = _uiState.value.contacts + newContact
        vault.saveContacts(updated)
        _uiState.update {
            it.copy(
                contacts = updated,
                logs = prependLog(it.logs, "Safety Circle Updated", "Added ${newContact.name} (${role.label})", "INFO")
            )
        }
        return null
    }

    fun deleteContact(id: String) {
        val updated = _uiState.value.contacts.filterNot { it.id == id }
        vault.saveContacts(updated)
        _uiState.update { it.copy(contacts = updated) }
    }

    fun updateMedicalNotes(notes: MedicalNotes) {
        vault.saveMedicalNotes(notes)
        _uiState.update {
            it.copy(
                medicalNotes = notes,
                logs = prependLog(it.logs, "Medical Vault Encrypted", "Updated Blood Group ${notes.bloodGroup} & emergency notes (AES-256-GCM).", "SAFE")
            )
        }
    }

    fun updateServerHost(host: String) {
        vault.saveServerHost(host)
        _uiState.update { it.copy(serverHostIp = host.trim()) }
    }

    fun toggleAudioEvidencePlayback() {
        val path = _uiState.value.audioClipPath ?: return
        if (_uiState.value.isPlayingEvidence) {
            audioEvidence.stopPlayback()
            _uiState.update { it.copy(isPlayingEvidence = false) }
        } else {
            audioEvidence.playClip(
                path = path,
                onStart = { _uiState.update { it.copy(isPlayingEvidence = true) } },
                onComplete = { _uiState.update { it.copy(isPlayingEvidence = false) } }
            )
        }
    }

    private fun vibrateSubtlePulse() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                v.vibrate(VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }

    private fun addLog(title: String, detail: String, severity: String) {
        _uiState.update { it.copy(logs = prependLog(it.logs, title, detail, severity)) }
    }

    private fun prependLog(
        current: List<GuardianEventLog>,
        title: String,
        detail: String,
        severity: String
    ): List<GuardianEventLog> {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        return (listOf(GuardianEventLog(time, title, detail, severity)) + current).take(20)
    }

    override fun onCleared() {
        super.onCleared()
        sensorEngine.release()
        audioEvidence.release()
    }
}
