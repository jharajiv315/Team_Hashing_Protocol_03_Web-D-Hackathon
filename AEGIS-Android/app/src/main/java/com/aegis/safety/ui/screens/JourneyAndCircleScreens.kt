package com.aegis.safety.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.safety.core.AegisUiState
import com.aegis.safety.core.ContactRole
import com.aegis.safety.core.MedicalNotes
import com.aegis.safety.ui.theme.AegisColors

/**
 * Screen 2: "Journey to home" matching the team UI/UX mockup with stylized Map Canvas + Bottom Sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyCheckInScreen(
    state: AegisUiState,
    onBackHome: () -> Unit,
    onStartJourney: (destination: String, etaMinutes: Int, demoSeconds: Int?) -> Unit,
    onExtendTenMin: () -> Unit,
    onMarkReachedSafely: () -> Unit,
    onHoldForSos: () -> Unit
) {
    var showTripOptions by remember { mutableStateOf(false) }
    var destinationInput by remember(state.journeyDestination) { mutableStateOf(state.journeyDestination) }

    val remainingLabel = if (state.journeyActive) {
        if (state.journeyRemainingSeconds >= 60) {
            "${(state.journeyRemainingSeconds + 59) / 60} min left"
        } else {
            "${state.journeyRemainingSeconds}s left (Demo)"
        }
    } else {
        "27 min left"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AegisColors.BgCanvas)
    ) {
        // Top Header: "< Journey to home ..."
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "‹",
                fontSize = 28.sp,
                color = AegisColors.TextPrimary,
                modifier = Modifier
                    .clickable { onBackHome() }
                    .padding(horizontal = 6.dp)
            )
            Text(
                text = if (state.journeyActive) "Journey to ${state.journeyDestination.substringBefore(" ")}" else "Journey to home",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = AegisColors.TextPrimary
            )
            Text(
                text = "•••",
                fontSize = 16.sp,
                color = AegisColors.TextPrimary,
                modifier = Modifier
                    .clickable { showTripOptions = true }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }

        // Map Visual Area + Overlapping White Sheet
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Clean Vector Map matching mockup (water edge, green parks, crisp road grid, blue route, home pin)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Cream land background
                    drawRect(color = Color(0xFFF3EFE7))

                    // Coastal water on left like Bandra West mockup
                    val water = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w * 0.25f, 0f)
                        lineTo(w * 0.14f, h * 0.55f)
                        lineTo(w * 0.21f, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(water, color = Color(0xFFD0E4F5))

                    // Soft mint park blocks
                    drawRect(color = Color(0xFFE0ECD7), topLeft = Offset(w * 0.34f, h * 0.12f), size = androidx.compose.ui.geometry.Size(w * 0.20f, h * 0.22f))
                    drawRect(color = Color(0xFFE0ECD7), topLeft = Offset(w * 0.62f, h * 0.48f), size = androidx.compose.ui.geometry.Size(w * 0.22f, h * 0.20f))

                    // Clean road lines
                    val roadColor = Color.White
                    val roadBorder = Color(0xFFE2DDD3)
                    val roads = listOf(
                        Pair(Offset(w * 0.22f, h * 0.10f), Offset(w * 0.95f, h * 0.22f)),
                        Pair(Offset(w * 0.18f, h * 0.46f), Offset(w * 0.95f, h * 0.36f)),
                        Pair(Offset(w * 0.16f, h * 0.72f), Offset(w * 0.92f, h * 0.65f)),
                        Pair(Offset(w * 0.45f, 0f), Offset(w * 0.38f, h)),
                        Pair(Offset(w * 0.72f, 0f), Offset(w * 0.66f, h))
                    )
                    roads.forEach { (a, b) ->
                        drawLine(roadBorder, a, b, strokeWidth = 10.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(roadColor, a, b, strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round)
                    }

                    // Blue route polyline from current location to Home pin
                    val startPt = Offset(w * 0.30f, h * 0.78f)
                    val destPt = Offset(w * 0.78f, h * 0.24f)
                    val route = Path().apply {
                        moveTo(startPt.x, startPt.y)
                        lineTo(w * 0.35f, h * 0.62f)
                        lineTo(w * 0.56f, h * 0.58f)
                        lineTo(w * 0.60f, h * 0.44f)
                        lineTo(w * 0.78f, h * 0.40f)
                        lineTo(destPt.x, destPt.y)
                    }
                    drawPath(
                        route,
                        color = Color(0xFF2B6CB0),
                        style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // Current Location Blue Halo Dot
                    drawCircle(Color(0xFF3B82F6).copy(alpha = 0.18f), radius = 20.dp.toPx(), center = startPt)
                    drawCircle(Color.White, radius = 9.dp.toPx(), center = startPt)
                    drawCircle(Color(0xFF2563EB), radius = 6.dp.toPx(), center = startPt)

                    // Destination Navy Pin
                    drawCircle(AegisColors.PrimaryNavy, radius = 13.dp.toPx(), center = destPt)
                    drawCircle(Color.White, radius = 5.dp.toPx(), center = destPt)
                }

                // Map Neighborhood Labels
                Text(
                    text = "Pali Hill",
                    fontSize = 11.sp,
                    color = Color(0xFF5A6577),
                    modifier = Modifier.padding(start = 240.dp, top = 28.dp)
                )
                Text(
                    text = "Bandra West",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF374151),
                    modifier = Modifier.padding(start = 138.dp, top = 125.dp)
                )

                // Floating GPS Recenter Button on map bottom-right
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 36.dp)
                        .size(40.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { showTripOptions = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text("⌖", fontSize = 18.sp, color = AegisColors.TextPrimary)
                }
            }

            // White Rounded Bottom Sheet (matching mockup)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .shadow(10.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(Color.White)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Drag Handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFD1D5DB))
                )

                // Sharing with 3 people + overlapping avatars
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(AegisColors.RingDotGreen)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sharing with ${state.contacts.size} people",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = AegisColors.TextPrimary
                        )
                    }

                    Row {
                        state.contacts.take(3).forEachIndexed { idx, c ->
                            Box(modifier = Modifier.offset(x = (-idx * 8).dp)) {
                                ContactAvatar(name = c.name, size = 32.dp)
                            }
                        }
                    }
                }

                // Estimated Arrival Time
                Column {
                    Text(
                        text = "Estimated arrival",
                        fontSize = 13.sp,
                        color = AegisColors.TextMuted
                    )
                    Text(
                        text = state.journeyEtaLabel,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = AegisColors.TextPrimary
                    )
                }

                // Time left + "+10 min" action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("◷", fontSize = 16.sp, color = AegisColors.TextSecondary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = remainingLabel,
                            fontSize = 14.sp,
                            color = AegisColors.TextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = "+10 min",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AegisColors.PrimaryNavy,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onExtendTenMin() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Presets row if not active yet, OR I've arrived if active
                if (state.journeyActive) {
                    Button(
                        onClick = onMarkReachedSafely,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AegisColors.PrimaryNavy)
                    ) {
                        Text("I've arrived", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onStartJourney(state.journeyDestination, 27, null) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AegisColors.PrimaryNavy)
                        ) {
                            Text("Start Trip", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                        OutlinedButton(
                            onClick = { onStartJourney(state.journeyDestination, 1, 12) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("12s Demo ETA", fontSize = 13.sp, color = AegisColors.WarnAmber, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                HoldForSosButton(onSosTriggered = onHoldForSos)
            }
        }
    }

    if (showTripOptions) {
        ModalBottomSheet(
            onDismissRequest = { showTripOptions = false },
            containerColor = AegisColors.BgCanvas
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Customize Trip Destination", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = destinationInput,
                    onValueChange = { destinationInput = it },
                    label = { Text("Destination") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Home" to "Home (Bandra West)",
                        "Cab Ride" to "Destination via Cab",
                        "Late Shift" to "Home (Late Shift)"
                    ).forEach { (label, dest) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(AegisColors.SurfaceCard)
                                .clickable {
                                    destinationInput = dest
                                    onStartJourney(dest, 27, null)
                                    showTripOptions = false
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(label, fontSize = 12.sp, color = AegisColors.PrimaryNavy, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Button(
                    onClick = {
                        onStartJourney(destinationInput.ifBlank { "Home" }, 1, 12)
                        showTripOptions = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = AegisColors.PrimaryNavy)
                ) {
                    Text("Start 12s Missed-ETA Demo", color = Color.White)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/**
 * Medical ID & Profile Tab (Tab 4: "Profile") matching clean light UI.
 */
@Composable
fun ProfileAndMedicalScreen(
    state: AegisUiState,
    onUpdateUserProfile: (name: String, phone: String) -> Unit,
    onUpdatePins: (safePin: String, duressPin: String) -> Unit,
    onSaveMedical: (MedicalNotes) -> Unit,
    onUpdateServerHost: (String) -> Unit,
    onOpenDisguise: () -> Unit,
    onOpenSensorControls: () -> Unit
) {
    var nameInput by remember(state.userName) { mutableStateOf(state.userName) }
    var phoneInput by remember(state.userPhone) { mutableStateOf(state.userPhone) }
    var safePinInput by remember(state.safePin) { mutableStateOf(state.safePin) }
    var duressPinInput by remember(state.duressPin) { mutableStateOf(state.duressPin) }
    var bloodGroup by remember(state.medicalNotes) { mutableStateOf(state.medicalNotes.bloodGroup) }
    var allergies by remember(state.medicalNotes) { mutableStateOf(state.medicalNotes.allergies) }
    var meds by remember(state.medicalNotes) { mutableStateOf(state.medicalNotes.medications) }
    var medNote by remember(state.medicalNotes) { mutableStateOf(state.medicalNotes.emergencyNote) }
    var hostInput by remember(state.serverHostIp) { mutableStateOf(state.serverHostIp) }
    var savedBanner by remember { mutableStateOf(false) }
    var pinSaved by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AegisColors.BgCanvas)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Fixed Profile Header (weight(1f) prevents squeezing Disguise button!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                ContactAvatar(name = state.userName, size = 52.dp, borderColor = AegisColors.BorderSubtle, borderWidth = 1.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(state.userName, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = AegisColors.TextPrimary)
                    Text("AES-256-GCM Vault • BAT ${state.batteryPct}%", fontSize = 11.sp, color = AegisColors.SafeEmerald)
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onOpenDisguise,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Disguise", fontSize = 12.sp, color = AegisColors.PrimaryNavy, maxLines = 1, softWrap = false)
            }
        }

        // Compliance Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(AegisColors.RoseBtnBg)
                .padding(12.dp)
        ) {
            Text(
                text = "SIMULATED PROTOTYPE: Alerts use test contacts only. AEGIS never contacts 112 or real emergency services.",
                fontSize = 12.sp,
                color = AegisColors.RoseBtnText,
                fontWeight = FontWeight.Medium
            )
        }

        // Profile Name & Security PINs Editor
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AegisColors.SurfaceCard)
                .border(1.dp, AegisColors.BorderSubtle, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Profile & Anti-Coercion PINs", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Display Name") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { phoneInput = it },
                    label = { Text("Your Mobile No.") },
                    modifier = Modifier.weight(1.2f),
                    singleLine = true
                )
                Button(
                    onClick = { onUpdateUserProfile(nameInput, phoneInput) },
                    colors = ButtonDefaults.buttonColors(containerColor = AegisColors.PrimaryNavy)
                ) {
                    Text("Save", color = Color.White)
                }
            }
            val listenTopic = com.aegis.safety.core.RemoteAlertRelay.topicForPhone(state.userPhone)
            Text(
                text = if (listenTopic != null) {
                    "Listening live for friend alerts on: $listenTopic ✓"
                } else {
                    "Enter your mobile number above so friends' alerts ring on this phone automatically."
                },
                fontSize = 11.sp,
                color = if (listenTopic != null) AegisColors.SafeEmerald else AegisColors.TextMuted
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = safePinInput,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { safePinInput = it; pinSaved = false } },
                    label = { Text("Safe PIN") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = duressPinInput,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { duressPinInput = it; pinSaved = false } },
                    label = { Text("Duress PIN") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Button(
                    onClick = {
                        onUpdatePins(safePinInput, duressPinInput)
                        pinSaved = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AegisColors.PrimaryNavy)
                ) {
                    Text(if (pinSaved) "✓" else "Set", color = Color.White)
                }
            }
        }

        // Medical ID Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(AegisColors.LavenderCardBg.copy(alpha = 0.55f))
                .border(1.dp, AegisColors.LavenderIcon.copy(alpha = 0.2f), RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MedicalPulseIcon(color = AegisColors.LavenderIcon, size = 20.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Medical ID (Auto-Attached on SOS)", style = MaterialTheme.typography.titleMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = bloodGroup,
                    onValueChange = { bloodGroup = it },
                    label = { Text("Blood Group") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = allergies,
                    onValueChange = { allergies = it },
                    label = { Text("Allergies") },
                    modifier = Modifier.weight(1.6f),
                    singleLine = true
                )
            }
            OutlinedTextField(
                value = meds,
                onValueChange = { meds = it },
                label = { Text("Medications") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = medNote,
                onValueChange = { medNote = it },
                label = { Text("Emergency Care Note") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onSaveMedical(MedicalNotes(bloodGroup, allergies, meds, medNote))
                    savedBanner = true
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AegisColors.PrimaryNavy)
            ) {
                Text(if (savedBanner) "Medical ID Encrypted ✓" else "Save Encrypted Medical ID", color = Color.White)
            }
        }

        // Sensor & Backend Sync Settings
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AegisColors.SurfaceCard)
                .border(1.dp, AegisColors.BorderSubtle, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("2-Device Live War-Room Sync", style = MaterialTheme.typography.titleMedium)
            Text("Status: ${state.backendSyncStatus}", fontSize = 12.sp, color = AegisColors.PrimaryNavy)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = hostInput,
                    onValueChange = { hostInput = it },
                    label = { Text("Laptop IP (Port 3001)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Button(
                    onClick = { onUpdateServerHost(hostInput) },
                    colors = ButtonDefaults.buttonColors(containerColor = AegisColors.PrimaryNavy)
                ) {
                    Text("Save", color = Color.White)
                }
            }
            OutlinedButton(onClick = onOpenSensorControls, modifier = Modifier.fillMaxWidth()) {
                Text("Open Live Sensor Verification", color = AegisColors.PrimaryNavy)
            }
        }
    }
}
