package com.aegis.safety.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.safety.core.AegisUiState
import com.aegis.safety.core.AlertStatus
import com.aegis.safety.ui.theme.AegisColors
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Screen 1: Clean AEGIS Home matching the team UI/UX mockup ("Good evening, Priya").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShieldHomeScreen(
    state: AegisUiState,
    onStartJourneyClick: () -> Unit,
    onSafetyCircleClick: () -> Unit,
    onMedicalIdClick: () -> Unit,
    onHoldForSos: () -> Unit,
    onSimulateDistress: () -> Unit,
    onSimulateDrop: () -> Unit,
    onToggleVoice: () -> Unit,
    onEnableDisguise: () -> Unit,
    onToggleSensorSheet: (Boolean) -> Unit,
    onOpenGuardianTab: () -> Unit
) {
    val isActiveAlert = state.alertStatus == AlertStatus.SOS_ACTIVE ||
        state.alertStatus == AlertStatus.DURESS_COERCED ||
        state.alertStatus == AlertStatus.BACKUP_ESCALATED ||
        state.alertStatus == AlertStatus.RESPONDED

    val orbit = rememberInfiniteTransition(label = "radarOrbit")
    val angleDeg by orbit.animateFloat(
        initialValue = -50f,
        targetValue = 310f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "dotAngle"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AegisColors.BgCanvas)
            .padding(horizontal = 22.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Brand Row + Greeting (exact mockup hierarchy)
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onToggleSensorSheet(true) }
                ) {
                    ShieldCheckIcon(color = AegisColors.PrimaryNavy, size = 26.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "A E G I S",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.sp,
                        color = AegisColors.TextPrimary
                    )
                }

                ContactAvatar(
                    name = state.userName,
                    size = 38.dp,
                    borderColor = AegisColors.BorderSubtle,
                    borderWidth = 1.dp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Good evening, ${state.userName}",
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                color = AegisColors.TextPrimary
            )

            // Active SOS Alert Banner if live
            if (isActiveAlert) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AegisColors.RoseBtnBg)
                        .border(1.dp, AegisColors.SosRed.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .clickable { onOpenGuardianTab() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${state.alertStatus.badge} — Tap for Guardian View",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AegisColors.SosRed
                    )
                    Text("→", fontWeight = FontWeight.Bold, color = AegisColors.SosRed)
                }
            }
        }

        // Centerpiece: Concentric Thin Radar Rings + Shield Check + Green Dot
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(214.dp)
                    .clickable { onToggleSensorSheet(true) },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension / 2f - 6.dp.toPx()
                    val rings = 6
                    for (i in 1..rings) {
                        val r = maxR * (0.36f + (0.64f * i / rings))
                        drawCircle(
                            color = AegisColors.RingBlue,
                            radius = r,
                            center = c,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                    // Green ready dot on outer ring
                    val rad = Math.toRadians(angleDeg.toDouble())
                    val dotPos = Offset(
                        x = c.x + (maxR * cos(rad)).toFloat(),
                        y = c.y + (maxR * sin(rad)).toFloat()
                    )
                    drawCircle(
                        color = if (isActiveAlert) AegisColors.SosRed else AegisColors.RingDotGreen,
                        radius = 4.5.dp.toPx(),
                        center = dotPos
                    )
                }
                ShieldCheckIcon(
                    color = if (isActiveAlert) AegisColors.SosRed else AegisColors.PrimaryNavy,
                    size = 44.dp,
                    strokeWidth = 2.6.dp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (isActiveAlert) "SOS Active" else "Ready when you are",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = AegisColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (state.falseAlarmSuppressedCount > 0 && !isActiveAlert) {
                    "Shake 3 times to trigger SOS • ${state.falseAlarmSuppressedCount} drop suppressed"
                } else {
                    "Shake 3 times to trigger SOS"
                },
                fontSize = 14.sp,
                color = AegisColors.TextMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(AegisColors.BgSoft)
                        .border(1.dp, AegisColors.BorderSubtle, RoundedCornerShape(999.dp))
                        .clickable { onToggleSensorSheet(true) }
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Sensors: ${String.format(Locale.US, "%.1f", state.motionGForce)}G ▾",
                        fontSize = 11.sp,
                        color = AegisColors.PrimaryNavy,
                        fontWeight = FontWeight.Medium
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (state.voiceListeningActive) AegisColors.RoseBtnBg else AegisColors.BgSoft)
                        .border(
                            1.dp,
                            if (state.voiceListeningActive) AegisColors.SosRed else AegisColors.BorderSubtle,
                            RoundedCornerShape(999.dp)
                        )
                        .clickable { onToggleVoice() }
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (state.voiceListeningActive) "Voice: ON (Say Bachao)" else "Voice Guard: OFF",
                        fontSize = 11.sp,
                        color = if (state.voiceListeningActive) AegisColors.SosRed else AegisColors.TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (state.voiceListeningActive) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = state.voiceStatusText,
                    fontSize = 11.sp,
                    color = AegisColors.SosRed,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Thumb-Zone Action Stack (exact mockup layout!)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onStartJourneyClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AegisColors.PrimaryNavy)
            ) {
                PaperPlaneIcon(color = Color.White, size = 18.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (state.journeyActive) "View active journey" else "Start a journey",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            // 3-Tile Quick Grid matching reference mockup: Circle | Medical ID | Discreet
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(68.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(AegisColors.LavenderCardBg)
                        .border(1.dp, AegisColors.LavenderIcon.copy(alpha = 0.24f), RoundedCornerShape(16.dp))
                        .clickable { onSafetyCircleClick() },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    PeopleCircleIcon(color = AegisColors.LavenderIcon, size = 20.dp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Circle", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AegisColors.TextPrimary)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(68.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(AegisColors.MintCardBg)
                        .border(1.dp, AegisColors.MintIcon.copy(alpha = 0.24f), RoundedCornerShape(16.dp))
                        .clickable { onMedicalIdClick() },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    MedicalPulseIcon(color = AegisColors.MintIcon, size = 20.dp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Medical ID", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AegisColors.TextPrimary)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(68.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFFBF2EA))
                        .border(1.dp, Color(0xFFE7CEB5), RoundedCornerShape(16.dp))
                        .clickable { onEnableDisguise() },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CalculatorTileIcon(color = Color(0xFF9A5B25), size = 20.dp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Discreet", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AegisColors.TextPrimary)
                }
            }

            HoldForSosButton(onSosTriggered = onHoldForSos)
        }
    }

    // Clean Live Sensor Verification Sheet (no hardcoded scenario chips)
    if (state.showSensorSheet) {
        ModalBottomSheet(
            onDismissRequest = { onToggleSensorSheet(false) },
            containerColor = AegisColors.BgCanvas
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Live Sensor Verification", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Real on-device accelerometer & ambient microphone analysis. Casual drops are suppressed; 3x shakes or distress audio start the silent countdown.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp
                )

                // Motion Sparkline + Mic Level
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AegisColors.SurfaceCard)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Accelerometer (Shake 3x)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${String.format(Locale.US, "%.2f", state.motionGForce)} G • Score ${state.threatConfidence}%",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = AegisColors.PrimaryNavy
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .padding(6.dp)
                    ) {
                        val pts = state.motionHistory
                        if (pts.size > 1) {
                            val path = Path()
                            val stepX = size.width / (pts.size - 1)
                            pts.forEachIndexed { i, g ->
                                val y = size.height - (((g - 0.5f) / 3.0f).coerceIn(0f, 1f) * size.height)
                                if (i == 0) path.moveTo(0f, y) else path.lineTo(i * stepX, y)
                            }
                            drawPath(path, color = AegisColors.PrimaryNavy, style = Stroke(2.dp.toPx()))
                        }
                    }
                    LinearProgressIndicator(
                        progress = { state.audioDbLevel.coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = AegisColors.SafeEmerald,
                        trackColor = Color.White
                    )
                }

                // Live Verification Result / Voice Status Banner inside sheet
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (state.voiceListeningActive) Color(0xFFFEF3C7)
                            else if (state.falseAlarmSuppressedCount > 0) AegisColors.MintCardBg
                            else AegisColors.SurfaceCard
                        )
                        .border(1.dp, AegisColors.BorderSubtle, RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (state.voiceListeningActive) state.voiceStatusText else state.sensorSheetStatus,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (state.voiceListeningActive) Color(0xFF92400E) else AegisColors.TextPrimary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            onToggleSensorSheet(false)
                            onSimulateDistress()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = AegisColors.SosRed)
                    ) {
                        Text("Simulate 3x Shake", color = Color.White, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onSimulateDrop,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Test False Drop", color = AegisColors.TextSecondary, fontSize = 12.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onToggleVoice,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (state.voiceListeningActive) "Stop Voice (Listening...)" else "Voice: \"Bachao\"",
                            color = if (state.voiceListeningActive) AegisColors.SosRed else AegisColors.PrimaryNavy,
                            fontSize = 12.sp
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onToggleSensorSheet(false)
                            onEnableDisguise()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Calculator Disguise", color = AegisColors.TextPrimary, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/**
 * Screen 3: Exact "Sending SOS in [7] seconds" countdown screen matching the team UI/UX mockup,
 * with "Cancel with PIN" opening the Normal PIN (1234) vs Duress PIN (9999) keypad sheet!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StealthCountdownOverlay(
    state: AegisUiState,
    onSendNow: () -> Unit,
    onOpenPinSheet: (Boolean) -> Unit,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onQuickSafeCancel: () -> Unit
) {
    val firstThree = state.contacts.take(3)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AegisColors.BgCanvas)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Motion Detected Waveform + Title
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 18.dp)
        ) {
            MotionWaveIcon(color = AegisColors.SosRed, size = 28.dp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Motion detected",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = AegisColors.SosRed
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Sending SOS in",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = AegisColors.TextPrimary
            )
        }

        // Centerpiece Countdown Ring
        Box(
            modifier = Modifier.size(210.dp),
            contentAlignment = Alignment.Center
        ) {
            val fraction = (state.countdownSeconds.toFloat() / state.countdownTotalSeconds.coerceAtLeast(1).toFloat())
                .coerceIn(0f, 1f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 9.dp.toPx()
                val pad = stroke / 2f + 4.dp.toPx()
                val arcSize = androidx.compose.ui.geometry.Size(size.width - pad * 2, size.height - pad * 2)
                drawArc(
                    color = AegisColors.SosTrack,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = stroke)
                )
                val sweep = fraction * 360f
                drawArc(
                    color = AegisColors.SosRed,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                // Indicator dot at tip of countdown arc
                val tipRad = Math.toRadians((-90f + sweep).toDouble())
                val radius = arcSize.width / 2f
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawCircle(
                    color = AegisColors.SosRed,
                    radius = 7.dp.toPx(),
                    center = Offset(cx + (radius * cos(tipRad)).toFloat(), cy + (radius * sin(tipRad)).toFloat())
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${state.countdownSeconds}",
                    fontSize = 68.sp,
                    fontWeight = FontWeight.Bold,
                    color = AegisColors.TextPrimary
                )
                Text(
                    text = "seconds",
                    fontSize = 15.sp,
                    color = AegisColors.TextMuted
                )
            }
        }

        // Sharing Contacts Row ("Your location will be shared with")
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Your location will be shared with",
                fontSize = 14.sp,
                color = AegisColors.TextMuted
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                firstThree.forEach { contact ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ContactAvatar(
                            name = contact.name,
                            size = 56.dp,
                            borderColor = AegisColors.BorderSubtle,
                            borderWidth = 1.dp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = contact.name.substringBefore(" "),
                            fontSize = 13.sp,
                            color = AegisColors.TextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Thumb-Zone Buttons ("Send now" + "Cancel with PIN")
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onSendNow,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AegisColors.SosRed)
            ) {
                Text("Send now", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
            OutlinedButton(
                onClick = { onOpenPinSheet(true) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Cancel with PIN", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = AegisColors.TextPrimary)
            }
        }
    }

    // PIN Bottom Sheet supporting Safe PIN (1234) & Duress PIN (9999)
    if (state.showPinSheet) {
        ModalBottomSheet(
            onDismissRequest = { onOpenPinSheet(false) },
            containerColor = AegisColors.BgCanvas
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Enter PIN to Cancel", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = state.pinFeedback.ifBlank {
                        "Safe PIN: ${state.safePin} (Cancel) • Duress PIN: ${state.duressPin} (Fake Cancel + Silent SOS)"
                    },
                    fontSize = 12.sp,
                    color = if (state.pinFeedback.isNotBlank()) AegisColors.SosRed else AegisColors.PrimaryNavy,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    repeat(4) { idx ->
                        val filled = idx < state.pinInput.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (filled) AegisColors.PrimaryNavy else AegisColors.SurfaceCard)
                                .border(1.dp, AegisColors.BorderSubtle, CircleShape)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                val padRows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("SAFE", "0", "⌫")
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    padRows.forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { key ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (key == "SAFE") AegisColors.MintCardBg
                                            else AegisColors.SurfaceCard
                                        )
                                        .clickable {
                                            when (key) {
                                                "⌫" -> onBackspace()
                                                "SAFE" -> onQuickSafeCancel()
                                                else -> onDigit(key)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (key == "SAFE") "Cancel" else key,
                                        fontSize = if (key == "SAFE") 13.sp else 19.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (key == "SAFE") AegisColors.MintIcon else AegisColors.TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
