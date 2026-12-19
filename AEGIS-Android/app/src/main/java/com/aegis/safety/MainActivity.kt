package com.aegis.safety

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.safety.core.AegisViewModel
import com.aegis.safety.core.AlertStatus
import com.aegis.safety.core.AppTab
import com.aegis.safety.ui.screens.CalculatorDisguiseScreen
import com.aegis.safety.ui.screens.CircleAndGuardianScreen
import com.aegis.safety.ui.screens.ConsentOnboardingScreen
import com.aegis.safety.ui.screens.JourneyCheckInScreen
import com.aegis.safety.ui.screens.PeopleCircleIcon
import com.aegis.safety.ui.screens.ProfileAndMedicalScreen
import com.aegis.safety.ui.screens.ShieldHomeScreen
import com.aegis.safety.ui.screens.StealthCountdownOverlay
import com.aegis.safety.ui.theme.AegisColors
import com.aegis.safety.ui.theme.AegisTheme

class MainActivity : ComponentActivity() {
    private val viewModel: AegisViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            )
        )
        setContent {
            AegisTheme {
                AegisRootApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AegisRootApp(viewModel: AegisViewModel) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val manifestHasSendSms = remember {
        runCatching {
            val pi = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            pi.requestedPermissions?.contains(Manifest.permission.SEND_SMS) == true
        }.getOrDefault(false)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.activateSensors()
    }

    // Request runtime permissions cleanly (including SEND_SMS only when declared in usbAutoSms build)
    LaunchedEffect(state.consent.consentAccepted) {
        if (state.consent.consentAccepted) {
            val perms = buildList {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
                add(Manifest.permission.RECORD_AUDIO)
                if (manifestHasSendSms) add(Manifest.permission.SEND_SMS)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            permissionLauncher.launch(perms.toTypedArray())
        }
    }

    if (!state.consent.consentAccepted) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AegisColors.BgCanvas)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ConsentOnboardingScreen(
                initialName = state.userName,
                initialPhone = state.userPhone,
                initialSafePin = state.safePin,
                initialDuressPin = state.duressPin,
                initialMedical = state.medicalNotes,
                contacts = state.contacts,
                onAddContact = { n, r, p, role -> viewModel.addOrUpdateContact(n, r, p, role) },
                onDeleteContact = { viewModel.deleteContact(it) },
                onFinishSetup = { loc, motion, mic, evidence, name, phone, safePin, duressPin, medical ->
                    viewModel.completeGuidedSetup(loc, motion, mic, evidence, name, phone, safePin, duressPin, medical)
                    val perms = buildList {
                        if (loc) {
                            add(Manifest.permission.ACCESS_FINE_LOCATION)
                            add(Manifest.permission.ACCESS_COARSE_LOCATION)
                        }
                        if (mic || evidence) {
                            add(Manifest.permission.RECORD_AUDIO)
                        }
                        if (manifestHasSendSms) add(Manifest.permission.SEND_SMS)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    if (perms.isNotEmpty()) {
                        permissionLauncher.launch(perms.toTypedArray())
                    }
                }
            )
        }
        return
    }

    if (state.disguiseMode) {
        CalculatorDisguiseScreen(
            safePin = state.safePin,
            showFakeCancelledBanner = state.disguiseFakeCancelledBanner,
            onSecretTriggerSos = { viewModel.triggerSilentSosFromCalculator() },
            onExitDisguise = { viewModel.toggleDisguiseMode(false) }
        )
        return
    }

    if (state.alertStatus == AlertStatus.COUNTDOWN) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AegisColors.BgCanvas)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            StealthCountdownOverlay(
                state = state,
                onSendNow = { viewModel.sendSosNow() },
                onOpenPinSheet = { viewModel.setShowPinSheet(it) },
                onDigit = { viewModel.appendPinDigit(it) },
                onBackspace = { viewModel.backspacePin() },
                onQuickSafeCancel = { viewModel.cancelAlertGeniunely() }
            )
        }
        return
    }

    Scaffold(
        containerColor = AegisColors.BgCanvas,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AegisColors.BgCanvas)
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(thickness = 1.dp, color = AegisColors.BorderSubtle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = tab == state.activeTab
                        val hasAlertBadge = tab == AppTab.CIRCLE && (
                            state.alertStatus == AlertStatus.SOS_ACTIVE ||
                                state.alertStatus == AlertStatus.DURESS_COERCED ||
                                state.alertStatus == AlertStatus.BACKUP_ESCALATED
                            )
                        val tint = when {
                            hasAlertBadge -> AegisColors.SosRed
                            selected -> AegisColors.PrimaryNavy
                            else -> AegisColors.TextMuted
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.selectTab(tab) }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            NavIcon(tab = tab, color = tint)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (hasAlertBadge) "${tab.label} •" else tab.label,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = tint
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(innerPadding)
        ) {
            when (state.activeTab) {
                AppTab.HOME -> ShieldHomeScreen(
                    state = state,
                    onStartJourneyClick = { viewModel.selectTab(AppTab.JOURNEYS) },
                    onSafetyCircleClick = {
                        viewModel.setCircleGuardianMode(false)
                        viewModel.selectTab(AppTab.CIRCLE)
                    },
                    onMedicalIdClick = { viewModel.selectTab(AppTab.PROFILE) },
                    onHoldForSos = { viewModel.simulateDistressTrigger("Hold-for-SOS Manual Trigger") },
                    onSimulateDistress = { viewModel.simulateDistressTrigger() },
                    onSimulateDrop = { viewModel.simulateCasualDropFalseAlarm() },
                    onToggleVoice = { viewModel.toggleVoiceKeyword() },
                    onEnableDisguise = { viewModel.toggleDisguiseMode(true) },
                    onToggleSensorSheet = { viewModel.setShowSensorSheet(it) },
                    onOpenGuardianTab = {
                        viewModel.setCircleGuardianMode(true)
                        viewModel.selectTab(AppTab.CIRCLE)
                    }
                )
                AppTab.JOURNEYS -> JourneyCheckInScreen(
                    state = state,
                    onBackHome = { viewModel.selectTab(AppTab.HOME) },
                    onStartJourney = { dest, mins, demoSecs -> viewModel.startJourney(dest, mins, demoSecs) },
                    onExtendTenMin = { viewModel.extendJourneyMinutes(10) },
                    onMarkReachedSafely = { viewModel.markReachedSafely() },
                    onHoldForSos = { viewModel.simulateDistressTrigger("Hold-for-SOS during Journey") }
                )
                AppTab.CIRCLE -> CircleAndGuardianScreen(
                    state = state,
                    onSwitchMode = { viewModel.setCircleGuardianMode(it) },
                    onAddContact = { n, r, p, role -> viewModel.addOrUpdateContact(n, r, p, role) },
                    onDeleteContact = { viewModel.deleteContact(it) },
                    onAcknowledge = { viewModel.acknowledgeAsGuardian(it) },
                    onConfirmSafety = { viewModel.confirmSafetyResolved() },
                    onResetIdle = { viewModel.resetToIdle() },
                    onToggleAudioPlayback = { viewModel.toggleAudioEvidencePlayback() }
                )
                AppTab.PROFILE -> ProfileAndMedicalScreen(
                    state = state,
                    onUpdateUserProfile = { n, p -> viewModel.updateUserProfile(n, p) },
                    onUpdatePins = { s, d -> viewModel.updatePins(s, d) },
                    onSaveMedical = { viewModel.updateMedicalNotes(it) },
                    onUpdateServerHost = { viewModel.updateServerHost(it) },
                    onOpenDisguise = { viewModel.toggleDisguiseMode(true) },
                    onOpenSensorControls = {
                        viewModel.selectTab(AppTab.HOME)
                        viewModel.setShowSensorSheet(true)
                    }
                )
            }
        }
    }
}

@Composable
private fun NavIcon(tab: AppTab, color: Color) {
    when (tab) {
        AppTab.HOME -> {
            Canvas(modifier = Modifier.size(22.dp)) {
                val w = size.width
                val h = size.height
                val p = Path().apply {
                    moveTo(w * 0.14f, h * 0.48f)
                    lineTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.86f, h * 0.48f)
                    lineTo(w * 0.80f, h * 0.48f)
                    lineTo(w * 0.80f, h * 0.86f)
                    lineTo(w * 0.20f, h * 0.86f)
                    lineTo(w * 0.20f, h * 0.48f)
                    close()
                }
                drawPath(p, color = color, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        AppTab.JOURNEYS -> {
            Canvas(modifier = Modifier.size(22.dp)) {
                val w = size.width
                val h = size.height
                val p = Path().apply {
                    moveTo(w * 0.22f, h * 0.78f)
                    cubicTo(w * 0.22f, h * 0.48f, w * 0.78f, h * 0.54f, w * 0.78f, h * 0.24f)
                }
                drawPath(p, color = color, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(color, radius = 3.dp.toPx(), center = Offset(w * 0.22f, h * 0.78f))
                drawCircle(color, radius = 3.dp.toPx(), center = Offset(w * 0.78f, h * 0.24f), style = Stroke(1.6.dp.toPx()))
            }
        }
        AppTab.CIRCLE -> {
            PeopleCircleIcon(color = color, size = 22.dp)
        }
        AppTab.PROFILE -> {
            Canvas(modifier = Modifier.size(22.dp)) {
                val w = size.width
                val h = size.height
                val s = 1.8.dp.toPx()
                drawCircle(color, radius = w * 0.16f, center = Offset(w * 0.5f, h * 0.32f), style = Stroke(s))
                drawArc(
                    color = color,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.56f),
                    size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.46f),
                    style = Stroke(s, cap = StrokeCap.Round)
                )
            }
        }
    }
}
