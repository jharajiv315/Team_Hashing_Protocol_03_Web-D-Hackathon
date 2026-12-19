package com.aegis.safety.core

enum class ContactRole(val label: String) {
    PRIMARY("Primary Guardian"),
    BACKUP("Backup Guardian (10s Escalation)"),
    CIRCLE("Safety Circle")
}

data class TrustedContact(
    val id: String,
    val name: String,
    val relation: String,
    val phone: String,
    val role: ContactRole
)

data class MedicalNotes(
    val bloodGroup: String = "O+",
    val allergies: String = "Penicillin, Sulfa drugs",
    val medications: String = "Inhaler (Asthma PRN)",
    val emergencyNote: String = "If unresponsive, contact Mummy first. Keep upright."
)

enum class TopScenario(
    val id: Int,
    val shortTitle: String,
    val fullTitle: String,
    val contextSummary: String,
    val suggestedRoute: String,
    val highlightTag: String
) {
    SUNSAAN_STALKING(
        id = 1,
        shortTitle = "Sunsaan Raasta",
        fullTitle = "1. Sunsaan Raasta / Peecha Karna (Priya 9:30 PM)",
        contextSummary = "3x pocket shake → subtle vibration → offline verification → 8s countdown → SOS + Medical notes + 10s trail.",
        suggestedRoute = "Office (CyberHub) → Ghar (Sector 21)",
        highlightTag = "Core Flow"
    ),
    CAB_WRONG_ROUTE(
        id = 2,
        shortTitle = "Cab Wrong Route",
        fullTitle = "2. Cab / Auto Mein Galat Route",
        contextSummary = "Journey check-in active + silent trigger → 10–15s live route updates + ETA miss auto-countdown.",
        suggestedRoute = "Metro Gate 3 → Hostel Campus (Cab)",
        highlightTag = "Live Route + ETA"
    ),
    LATE_SHIFT_STUDENT(
        id = 3,
        shortTitle = "Late Shift / Student",
        fullTitle = "3. Late Shift / Student Akele Ghar Wapas",
        contextSummary = "One-tap trip check-in → 'Reached Safely' confirmation or auto-countdown if ETA missed.",
        suggestedRoute = "Coaching / Office Shift → Home",
        highlightTag = "Check-In Guard"
    ),
    CROWD_HARASSMENT(
        id = 4,
        shortTitle = "Crowd Harassment",
        fullTitle = "4. Bheed Mein Harassment (Bus / Train / Metro)",
        contextSummary = "Silent shake / Hindi-EN voice keyword + Calculator Disguise + Consent-based audio evidence clip.",
        suggestedRoute = "Rajiv Chowk Metro → Home",
        highlightTag = "Disguise + Audio"
    ),
    MEDICAL_EMERGENCY(
        id = 5,
        shortTitle = "Medical Emergency",
        fullTitle = "5. Medical Emergency (Chakkar / Heart / Accident)",
        contextSummary = "User cannot speak or type → silent trigger attaches Blood Group, Allergies & Medicines to SOS.",
        suggestedRoute = "Current Location (Medical Alert)",
        highlightTag = "Life-Saving Notes"
    )
}

enum class AlertStatus(val badge: String) {
    IDLE("SHIELD ARMED"),
    COUNTDOWN("VERIFYING • SILENT COUNTDOWN"),
    SOS_ACTIVE("SOS SENT • AWAITING RESPONSE"),
    DURESS_COERCED("DURESS COERCED • SILENT SOS"),
    BACKUP_ESCALATED("ESCALATED TO BACKUP GUARDIAN"),
    RESPONDED("GUARDIAN RESPONDING (EN ROUTE)"),
    CANCELLED("CANCELLED (FALSE ALARM)"),
    SAFETY_CONFIRMED("SAFETY CONFIRMED")
}

data class LocationPoint(
    val lat: Double,
    val lng: Double,
    val label: String,
    val timestampMs: Long,
    val batteryPct: Int,
    val isSimulated: Boolean
)

data class ConsentSettings(
    val consentAccepted: Boolean = false,
    val allowLocation: Boolean = true,
    val allowMotionSensors: Boolean = true,
    val allowMicrophone: Boolean = true,
    val allowEvidenceAudio: Boolean = true,
    val allowVoiceKeyword: Boolean = false
)

data class GuardianEventLog(
    val timeText: String,
    val title: String,
    val detail: String,
    val severity: String = "INFO" // INFO, WARN, CRITICAL, SAFE
)

enum class AppTab(val label: String) {
    HOME("Home"),
    JOURNEYS("Journeys"),
    CIRCLE("Circle"),
    PROFILE("Profile")
}

data class AegisUiState(
    val activeTab: AppTab = AppTab.HOME,
    val circleShowGuardianView: Boolean = false,
    val userName: String = "Priya",
    val userPhone: String = "",
    val safePin: String = "1234",
    val duressPin: String = "9999",
    val incomingFriendAlert: IncomingRelayAlert? = null,
    val selectedScenario: TopScenario = TopScenario.SUNSAAN_STALKING,
    val consent: ConsentSettings = ConsentSettings(),
    val contacts: List<TrustedContact> = defaultContacts(),
    val medicalNotes: MedicalNotes = MedicalNotes(),
    val alertStatus: AlertStatus = AlertStatus.IDLE,
    val alertId: String = "",
    val triggerReason: String = "Shake 3 times to trigger SOS",
    val motionGForce: Float = 1.0f,
    val motionHistory: List<Float> = List(24) { 1.0f },
    val audioDbLevel: Float = 0.12f,
    val threatConfidence: Int = 0,
    val falseAlarmSuppressedCount: Int = 0,
    val sensorSheetStatus: String = "Sensors active. Shake 3x or test triggers below.",
    val countdownSeconds: Int = 5,
    val countdownTotalSeconds: Int = 5,
    val backupEscalationSeconds: Int = 10,
    val respondingGuardianName: String? = null,
    val disguiseMode: Boolean = false,
    val disguiseFakeCancelledBanner: Boolean = false,
    val showPinSheet: Boolean = false,
    val showSensorSheet: Boolean = false,
    val pinInput: String = "",
    val pinFeedback: String = "",
    val journeyActive: Boolean = false,
    val journeyDestination: String = "Home (Bandra West)",
    val journeyEtaLabel: String = "10:15 PM",
    val journeyRemainingSeconds: Int = 27 * 60,
    val journeyTotalSeconds: Int = 27 * 60,
    val journeyStatusText: String = "Ready to start safe journey",
    val locationTrail: List<LocationPoint> = emptyList(),
    val batteryPct: Int = 82,
    val audioClipPath: String? = null,
    val isRecordingEvidence: Boolean = false,
    val isPlayingEvidence: Boolean = false,
    val voiceListeningActive: Boolean = false,
    val voiceStatusText: String = "Tap Voice Trigger & say \"Bachao\" or \"Help\"",
    val lastDetectedKeyword: String? = null,
    val simulatedSmsText: String = "",
    val smsDeliveryStatus: String = "",
    val trackingUrl: String = "",
    val serverHostIp: String = "192.168.1.100",
    val backendSyncStatus: String = "Local Simulation (Offline-Ready)",
    val offlineQueueCount: Int = 0,
    val logs: List<GuardianEventLog> = emptyList(),
    val encryptionActive: Boolean = true
)

fun defaultContacts(): List<TrustedContact> = listOf(
    TrustedContact("c1", "Mum", "Mother", "+91 98110 00001", ContactRole.PRIMARY),
    TrustedContact("c2", "Aarav", "Brother", "+91 98110 00002", ContactRole.BACKUP),
    TrustedContact("c3", "Riya", "Best Friend", "+91 98110 00003", ContactRole.CIRCLE)
)
