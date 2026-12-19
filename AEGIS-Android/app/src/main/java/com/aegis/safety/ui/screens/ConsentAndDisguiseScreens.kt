package com.aegis.safety.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.safety.core.ContactRole
import com.aegis.safety.core.MedicalNotes
import com.aegis.safety.core.TrustedContact
import com.aegis.safety.ui.theme.AegisColors

/**
 * 3-Step Guided Onboarding Wizard:
 * Step 1: Consent & Permissions
 * Step 2: User Profile, Custom Safe PIN & Duress PIN, Medical ID
 * Step 3: Trusted Contacts Setup (before entering Home)
 */
@Composable
fun ConsentOnboardingScreen(
    initialName: String,
    initialPhone: String,
    initialSafePin: String,
    initialDuressPin: String,
    initialMedical: MedicalNotes,
    contacts: List<TrustedContact>,
    onAddContact: (name: String, relation: String, phone: String, role: ContactRole) -> String?,
    onDeleteContact: (id: String) -> Unit,
    onFinishSetup: (
        loc: Boolean,
        motion: Boolean,
        mic: Boolean,
        evidence: Boolean,
        userName: String,
        userPhone: String,
        safePin: String,
        duressPin: String,
        medicalNotes: MedicalNotes
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }

    // Step 1
    var allowLocation by remember { mutableStateOf(true) }
    var allowMotion by remember { mutableStateOf(true) }
    var allowMic by remember { mutableStateOf(true) }
    var allowEvidence by remember { mutableStateOf(true) }

    // Step 2
    var userName by remember { mutableStateOf(initialName) }
    var userPhone by remember { mutableStateOf(initialPhone) }
    var safePin by remember { mutableStateOf(initialSafePin) }
    var duressPin by remember { mutableStateOf(initialDuressPin) }
    var bloodGroup by remember { mutableStateOf(initialMedical.bloodGroup) }
    var allergies by remember { mutableStateOf(initialMedical.allergies) }
    var meds by remember { mutableStateOf(initialMedical.medications) }
    var pinError by remember { mutableStateOf<String?>(null) }

    // Step 3
    var cName by remember { mutableStateOf("") }
    var cRelation by remember { mutableStateOf("") }
    var cPhone by remember { mutableStateOf("") }
    var cRole by remember { mutableStateOf(ContactRole.PRIMARY) }
    var contactError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AegisColors.BgCanvas)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(AegisColors.RingBlue.copy(alpha = 0.45f))
                        .border(1.dp, AegisColors.PrimaryNavy.copy(alpha = 0.2f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "SETUP STEP $step OF 3",
                        style = MaterialTheme.typography.labelMedium,
                        color = AegisColors.PrimaryNavy
                    )
                }
                Text(
                    text = "AES-256-GCM",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = AegisColors.SafeEmerald,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (step) {
                1 -> {
                    Text("Welcome to AEGIS", style = MaterialTheme.typography.headlineSmall, fontSize = 26.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Before we start, review permissions and privacy controls.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(AegisColors.RoseBtnBg)
                            .border(1.dp, AegisColors.SosRed.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "DEMO ONLY: Uses consenting test contacts and simulated alerts. Never dials 112 or police.",
                            style = MaterialTheme.typography.labelMedium,
                            color = AegisColors.RoseBtnText
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    ConsentToggleCard("Location & Live Trail", "Shares GPS during SOS or Journey Check-in.", allowLocation) { allowLocation = it }
                    Spacer(modifier = Modifier.height(10.dp))
                    ConsentToggleCard("Motion Sensors (Shake)", "Detects 3x shakes; suppresses casual drops.", allowMotion) { allowMotion = it }
                    Spacer(modifier = Modifier.height(10.dp))
                    ConsentToggleCard("Microphone & Voice Trigger", "Listens for \"Bachao\" / \"Help\" when armed.", allowMic) { allowMic = it }
                    Spacer(modifier = Modifier.height(10.dp))
                    ConsentToggleCard("Audio Evidence Clip (8s)", "Records short clip only on SOS.", allowEvidence) { allowEvidence = it }
                }

                2 -> {
                    Text("Profile & Security PINs", style = MaterialTheme.typography.headlineSmall, fontSize = 24.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Set your name, Safe Cancel PIN, Duress Fake-Cancel PIN, and Medical ID.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = userName,
                        onValueChange = { userName = it },
                        label = { Text("Your Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = userPhone,
                        onValueChange = { userPhone = it },
                        label = { Text("Your Mobile No. (for receiving Guardian alerts)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = safePin,
                            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { safePin = it; pinError = null } },
                            label = { Text("Safe PIN (Cancel)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = duressPin,
                            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { duressPin = it; pinError = null } },
                            label = { Text("Duress PIN (Silent SOS)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    if (pinError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(pinError!!, fontSize = 12.sp, color = AegisColors.SosRed)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Emergency Medical Info", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            modifier = Modifier.weight(1.5f),
                            singleLine = true
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = meds,
                        onValueChange = { meds = it },
                        label = { Text("Medications / Key Note") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                3 -> {
                    Text("Add Trusted Contacts", style = MaterialTheme.typography.headlineSmall, fontSize = 24.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Enter your own or your team member's phone number to test real calling and SOS alerts.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    contacts.forEach { c ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AegisColors.SurfaceCard)
                                .border(1.dp, AegisColors.BorderSubtle, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${c.name} (${c.relation})", fontWeight = FontWeight.SemiBold, color = AegisColors.TextPrimary)
                                Text("${c.phone} • ${c.role.name}", fontSize = 12.sp, color = AegisColors.TextMuted)
                            }
                            if (contacts.size > 1) {
                                Text(
                                    text = "Remove",
                                    fontSize = 12.sp,
                                    color = AegisColors.SosRed,
                                    modifier = Modifier.clickable { onDeleteContact(c.id) }.padding(6.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = cName, onValueChange = { cName = it; contactError = null }, label = { Text("Contact Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = cRelation, onValueChange = { cRelation = it }, label = { Text("Relation") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = cPhone, onValueChange = { cPhone = it; contactError = null }, label = { Text("Phone (+91...)") }, modifier = Modifier.weight(1.3f), singleLine = true)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ContactRole.entries.forEach { role ->
                            val active = role == cRole
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) AegisColors.PrimaryNavy else AegisColors.SurfaceCard)
                                    .border(1.dp, AegisColors.BorderSubtle, RoundedCornerShape(10.dp))
                                    .clickable { cRole = role }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(role.name, fontSize = 11.sp, color = if (active) Color.White else AegisColors.TextMuted, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    if (contactError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(contactError!!, fontSize = 12.sp, color = AegisColors.SosRed)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val err = onAddContact(cName, cRelation, cPhone, cRole)
                            contactError = err
                            if (err == null) {
                                cName = ""; cRelation = ""; cPhone = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("+ Add Contact", color = AegisColors.PrimaryNavy, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Bottom Navigation Controls
        Column(modifier = Modifier.padding(top = 20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (step > 1) {
                    OutlinedButton(
                        onClick = { step-- },
                        modifier = Modifier.weight(0.7f).height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Back", color = AegisColors.TextPrimary)
                    }
                }
                Button(
                    onClick = {
                        when (step) {
                            1 -> step = 2
                            2 -> {
                                if (safePin.length != 4 || duressPin.length != 4) {
                                    pinError = "Both PINs must be 4 digits."
                                } else if (safePin == duressPin) {
                                    pinError = "Safe PIN and Duress PIN must be different."
                                } else {
                                    step = 3
                                }
                            }
                            3 -> {
                                onFinishSetup(
                                    allowLocation,
                                    allowMotion,
                                    allowMic,
                                    allowEvidence,
                                    userName,
                                    userPhone,
                                    safePin,
                                    duressPin,
                                    initialMedical.copy(
                                        bloodGroup = bloodGroup.ifBlank { "O+" },
                                        allergies = allergies.ifBlank { "None" },
                                        medications = meds.ifBlank { "None" }
                                    )
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1.3f).height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AegisColors.PrimaryNavy)
                ) {
                    Text(
                        text = if (step < 3) "Continue →" else "Start AEGIS Shield",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsentToggleCard(
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AegisColors.SurfaceCard)
            .border(1.dp, AegisColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = desc, style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp, color = AegisColors.TextMuted)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AegisColors.PrimaryNavy
            )
        )
    }
}

/**
 * Optimized Flagship Calculator Disguise Screen.
 * Looks 100% authentic: full arithmetic (+, -, ×, ÷, %, +/-, decimals), expression history,
 * triple-tap header or enter "<safePin>=" (or long-press AC) to return, and "911=" silently triggers SOS!
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalculatorDisguiseScreen(
    safePin: String,
    showFakeCancelledBanner: Boolean,
    onSecretTriggerSos: () -> Unit,
    onExitDisguise: () -> Unit
) {
    var display by remember { mutableStateOf("0") }
    var historyLine by remember { mutableStateOf("") }
    var storedValue by remember { mutableStateOf<Double?>(null) }
    var activeOp by remember { mutableStateOf<String?>(null) }
    var resetInput by remember { mutableStateOf(false) }
    var secretDigits by remember { mutableStateOf("") }
    var headerTapCount by remember { mutableIntStateOf(0) }

    BackHandler { onExitDisguise() }

    fun formatNum(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return "Error"
        return if (v % 1.0 == 0.0 && kotlin.math.abs(v) < 1e12) {
            v.toLong().toString()
        } else {
            String.format("%.4f", v).trimEnd('0').trimEnd('.')
        }
    }

    fun applyOp(a: Double, b: Double, op: String): Double = when (op) {
        "+" -> a + b
        "-" -> a - b
        "×" -> a * b
        "÷" -> if (b != 0.0) a / b else Double.NaN
        else -> b
    }

    fun onKey(key: String) {
        when (key) {
            "AC" -> {
                display = "0"
                historyLine = ""
                storedValue = null
                activeOp = null
                resetInput = false
                secretDigits = ""
            }
            "±" -> {
                val v = display.toDoubleOrNull() ?: return
                display = formatNum(-v)
            }
            "%" -> {
                val v = display.toDoubleOrNull() ?: return
                display = formatNum(v / 100.0)
                resetInput = true
            }
            "⌫" -> {
                if (!resetInput) {
                    display = if (display.length > 1) display.dropLast(1) else "0"
                    secretDigits = secretDigits.dropLast(1)
                }
            }
            "+", "-", "×", "÷" -> {
                val curr = display.toDoubleOrNull() ?: 0.0
                val result = if (storedValue != null && activeOp != null && !resetInput) {
                    applyOp(storedValue!!, curr, activeOp!!)
                } else curr
                storedValue = result
                activeOp = key
                display = formatNum(result)
                historyLine = "${formatNum(result)} $key"
                resetInput = true
                secretDigits = ""
            }
            "=" -> {
                if (secretDigits == "911") {
                    secretDigits = ""
                    onSecretTriggerSos()
                    display = "0"
                    historyLine = ""
                    return
                }
                if (secretDigits == safePin) {
                    secretDigits = ""
                    onExitDisguise()
                    return
                }
                val a = storedValue
                val b = display.toDoubleOrNull()
                if (a != null && b != null && activeOp != null) {
                    val res = applyOp(a, b, activeOp!!)
                    historyLine = "${formatNum(a)} $activeOp ${formatNum(b)} ="
                    display = formatNum(res)
                    storedValue = null
                    activeOp = null
                    resetInput = true
                }
                secretDigits = ""
            }
            "." -> {
                if (resetInput) {
                    display = "0."
                    resetInput = false
                } else if (!display.contains(".")) {
                    display += "."
                }
            }
            else -> {
                secretDigits = (secretDigits + key).takeLast(6)
                display = if (display == "0" || resetInput) {
                    resetInput = false
                    key
                } else {
                    (display + key).take(12)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0F14))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Clean Header with visible Back button + Triple-tap safety
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1A1E29))
                    .clickable { onExitDisguise() }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text("‹", color = Color(0xFF60A5FA), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Back", color = Color(0xFFE5E7EB), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            Text(
                text = "Calculator",
                color = Color(0xFF9CA3AF),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable {
                    headerTapCount++
                    if (headerTapCount >= 3) {
                        headerTapCount = 0
                        onExitDisguise()
                    }
                }
            )
            if (showFakeCancelledBanner) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF1F2937))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Alert Cancelled ✓", color = Color(0xFF34D399), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Spacer(modifier = Modifier.width(48.dp))
            }
        }

        // Large Authentic Display
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = historyLine,
                color = Color(0xFF6B7280),
                fontSize = 20.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = display,
                color = Color.White,
                fontSize = if (display.length > 9) 40.sp else 58.sp,
                fontWeight = FontWeight.Light,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
        }

        // Clean 4x5 Calculator Pad
        val rows = listOf(
            listOf("AC", "±", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "⌫", "=")
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { key ->
                        val isTopFunc = key in listOf("AC", "±", "%")
                        val isOp = key in listOf("÷", "×", "-", "+")
                        val isEq = key == "="
                        val bgColor = when {
                            isEq -> Color(0xFF285386)
                            isOp -> Color(0xFF1E293B)
                            isTopFunc -> Color(0xFF272B36)
                            else -> Color(0xFF161922)
                        }
                        val txtColor = when {
                            isEq -> Color.White
                            isOp -> Color(0xFF60A5FA)
                            isTopFunc -> Color(0xFFE5E7EB)
                            else -> Color.White
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp)
                                .clip(CircleShape)
                                .background(bgColor)
                                .border(1.dp, Color.White.copy(alpha = 0.06f), CircleShape)
                                .combinedClickable(
                                    onClick = { onKey(key) },
                                    onLongClick = {
                                        if (key == "AC" || key == "=") onExitDisguise()
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = key,
                                color = txtColor,
                                fontSize = 24.sp,
                                fontWeight = if (isOp || isEq) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}
