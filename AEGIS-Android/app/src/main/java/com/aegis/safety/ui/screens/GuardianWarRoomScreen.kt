package com.aegis.safety.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.safety.core.AegisNotificationHelper
import com.aegis.safety.core.AegisUiState
import com.aegis.safety.core.AlertStatus
import com.aegis.safety.core.ContactRole
import com.aegis.safety.core.SmsDispatcher
import com.aegis.safety.ui.theme.AegisColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tab 3 ("Circle"): Clean toggle between Safety Circle management and Guardian Live War-Room!
 */
@Composable
fun CircleAndGuardianScreen(
    state: AegisUiState,
    onSwitchMode: (showGuardian: Boolean) -> Unit,
    onAddContact: (name: String, relation: String, phone: String, role: ContactRole) -> String?,
    onDeleteContact: (id: String) -> Unit,
    onAcknowledge: (guardianName: String) -> Unit,
    onConfirmSafety: () -> Unit,
    onResetIdle: () -> Unit,
    onToggleAudioPlayback: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AegisColors.BgCanvas)
    ) {
        // Clean Segmented Switcher at top
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(AegisColors.SurfaceCard)
                .padding(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (!state.circleShowGuardianView) Color.White else Color.Transparent)
                    .clickable { onSwitchMode(false) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Safety Circle (${state.contacts.size})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (!state.circleShowGuardianView) AegisColors.PrimaryNavy else AegisColors.TextMuted
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (state.circleShowGuardianView) Color.White else Color.Transparent)
                    .clickable { onSwitchMode(true) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                val hasActive = state.alertStatus == AlertStatus.SOS_ACTIVE ||
                    state.alertStatus == AlertStatus.DURESS_COERCED ||
                    state.alertStatus == AlertStatus.BACKUP_ESCALATED
                Text(
                    text = if (hasActive) "Guardian Mode •!" else "Guardian Mode",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        hasActive -> AegisColors.SosRed
                        state.circleShowGuardianView -> AegisColors.PrimaryNavy
                        else -> AegisColors.TextMuted
                    }
                )
            }
        }

        if (!state.circleShowGuardianView) {
            SafetyCircleManagerView(
                state = state,
                onAddContact = onAddContact,
                onDeleteContact = onDeleteContact
            )
        } else {
            GuardianWarRoomContent(
                state = state,
                onAcknowledge = onAcknowledge,
                onConfirmSafety = onConfirmSafety,
                onResetIdle = onResetIdle,
                onToggleAudioPlayback = onToggleAudioPlayback
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SafetyCircleManagerView(
    state: AegisUiState,
    onAddContact: (String, String, String, ContactRole) -> String?,
    onDeleteContact: (String) -> Unit
) {
    val context = LocalContext.current
    var showAddSheet by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var relation by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(ContactRole.PRIMARY) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Trusted Contacts", style = MaterialTheme.typography.titleMedium)
                Text("AES-256-GCM Encrypted Locally", fontSize = 11.sp, color = AegisColors.SafeEmerald)
            }
            Button(
                onClick = {
                    validationError = null
                    showAddSheet = true
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AegisColors.PrimaryNavy)
            ) {
                Text("+ Add Number", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        state.contacts.forEach { contact ->
            val roleColor = when (contact.role) {
                ContactRole.PRIMARY -> AegisColors.SosRed
                ContactRole.BACKUP -> AegisColors.WarnAmber
                ContactRole.CIRCLE -> AegisColors.MintIcon
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AegisColors.SurfaceCard)
                    .border(1.dp, AegisColors.BorderSubtle, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        ContactAvatar(name = contact.name, size = 44.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("${contact.name} (${contact.relation})", fontWeight = FontWeight.SemiBold, color = AegisColors.TextPrimary)
                            Text(contact.phone, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = AegisColors.TextMuted)
                            Text(contact.role.label, fontSize = 11.sp, color = roleColor, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (state.contacts.size > 1) {
                        Text(
                            text = "Remove",
                            fontSize = 12.sp,
                            color = AegisColors.SosRed,
                            modifier = Modifier
                                .clickable { onDeleteContact(contact.id) }
                                .padding(8.dp)
                        )
                    }
                }

                // Real Dialer Call + Test SMS + WhatsApp buttons for checking reachability
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phone}"))
                            runCatching { context.startActivity(dialIntent) }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Call", fontSize = 12.sp, color = AegisColors.PrimaryNavy, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            val smsBody = state.simulatedSmsText.ifBlank {
                                "${state.userName} is testing AEGIS safety alert reachability."
                            }
                            SmsDispatcher.openSmsComposer(context, contact.phone, smsBody)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("SMS", fontSize = 12.sp, color = AegisColors.MintIcon, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            val body = state.simulatedSmsText.ifBlank {
                                "${state.userName} is testing AEGIS safety alert reachability."
                            }
                            SmsDispatcher.openWhatsAppMessage(context, contact.phone, body)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("WhatsApp", fontSize = 11.sp, color = AegisColors.MintIcon, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    // Clean Keyboard-Aware Bottom Sheet so typing a phone number never gets covered!
    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            containerColor = AegisColors.BgCanvas
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Add Trusted Contact", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; validationError = null },
                    label = { Text("Name (e.g., Aryan)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = relation,
                        onValueChange = { relation = it },
                        label = { Text("Relation") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; validationError = null },
                        label = { Text("Phone (+91...)") },
                        modifier = Modifier.weight(1.3f),
                        singleLine = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ContactRole.entries.forEach { role ->
                        val active = role == selectedRole
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) AegisColors.PrimaryNavy else AegisColors.SurfaceCard)
                                .border(1.dp, AegisColors.BorderSubtle, RoundedCornerShape(10.dp))
                                .clickable { selectedRole = role }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(role.name, fontSize = 11.sp, color = if (active) Color.White else AegisColors.TextMuted, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (validationError != null) {
                    Text(validationError!!, fontSize = 12.sp, color = AegisColors.SosRed)
                }
                Button(
                    onClick = {
                        val err = onAddContact(name, relation, phone, selectedRole)
                        validationError = err
                        if (err == null) {
                            name = ""
                            relation = ""
                            phone = ""
                            showAddSheet = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AegisColors.PrimaryNavy)
                ) {
                    Text("Save Contact", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun GuardianWarRoomContent(
    state: AegisUiState,
    onAcknowledge: (guardianName: String) -> Unit,
    onConfirmSafety: () -> Unit,
    onResetIdle: () -> Unit,
    onToggleAudioPlayback: () -> Unit
) {
    val context = LocalContext.current
    val primaryGuardian = state.contacts.firstOrNull { it.role == ContactRole.PRIMARY } ?: state.contacts.firstOrNull()
    val backupGuardian = state.contacts.firstOrNull { it.role == ContactRole.BACKUP } ?: state.contacts.getOrNull(1)

    val isSosActive = state.alertStatus == AlertStatus.SOS_ACTIVE ||
        state.alertStatus == AlertStatus.DURESS_COERCED ||
        state.alertStatus == AlertStatus.BACKUP_ESCALATED ||
        state.alertStatus == AlertStatus.RESPONDED

    val statusColor = when (state.alertStatus) {
        AlertStatus.DURESS_COERCED, AlertStatus.BACKUP_ESCALATED, AlertStatus.SOS_ACTIVE -> AegisColors.SosRed
        AlertStatus.RESPONDED -> AegisColors.WarnAmber
        AlertStatus.SAFETY_CONFIRMED, AlertStatus.CANCELLED -> AegisColors.SafeEmerald
        else -> AegisColors.PrimaryNavy
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Incoming Live Friend Alert Card (if another phone triggered an SOS to your number!)
        val incoming = state.incomingFriendAlert
        if (incoming != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(AegisColors.RoseBtnBg)
                    .border(1.5.dp, AegisColors.SosRed, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(incoming.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AegisColors.SosRed)
                Text(incoming.message, fontSize = 13.sp, color = AegisColors.TextPrimary)
                Button(
                    onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(incoming.mapUrl))) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AegisColors.SosRed),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("OPEN LIVE LOCATION", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Alert Status Card + 10s Backup Escalation
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(AegisColors.SurfaceCard)
                .border(1.dp, statusColor.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(statusColor.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(state.alertStatus.badge, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = statusColor)
                }
                if (state.alertId.isNotEmpty()) {
                    Text(state.alertId, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = AegisColors.TextMuted)
                }
            }

            if (isSosActive) {
                Text("AEGIS TEST ALERT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AegisColors.SosRed)
                Text("${state.userName} may need assistance", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = AegisColors.TextPrimary)
                Text("${state.triggerReason} • Battery ${state.batteryPct}%", style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp)

                // Clean Visual Route Map Card matching reference mockup (dotted navy trail + pulsing red pin)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFE3EFE5))
                        .border(1.dp, AegisColors.BorderSubtle, RoundedCornerShape(14.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val trail = Path().apply {
                            moveTo(w * 0.10f, h * 0.85f)
                            cubicTo(w * 0.35f, h * 0.72f, w * 0.55f, h * 0.46f, w * 0.82f, h * 0.24f)
                        }
                        drawPath(
                            trail,
                            color = AegisColors.PrimaryNavy,
                            style = Stroke(
                                width = 3.2.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                            )
                        )
                        val pin = Offset(w * 0.82f, h * 0.24f)
                        drawCircle(AegisColors.SosRed.copy(alpha = 0.22f), radius = 18.dp.toPx(), center = pin)
                        drawCircle(AegisColors.SosRed, radius = 7.dp.toPx(), center = pin)
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.92f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        val pt = state.locationTrail.lastOrNull()
                        Text(
                            text = if (pt != null) "${pt.label} • ${String.format(Locale.US, "%.4f, %.4f", pt.lat, pt.lng)}" else "Live trail active",
                            fontSize = 11.sp,
                            color = AegisColors.TextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (state.alertStatus == AlertStatus.SOS_ACTIVE || state.alertStatus == AlertStatus.DURESS_COERCED) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFEF3C7))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "10s Backup SLA: ${state.backupEscalationSeconds}s → Escalating to ${backupGuardian?.name ?: "Aarav"} if ${primaryGuardian?.name ?: "Mum"} doesn't respond.",
                            fontSize = 12.sp,
                            color = Color(0xFF92400E),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else if (state.alertStatus == AlertStatus.BACKUP_ESCALATED) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(AegisColors.RoseBtnBg)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "NO RESPONSE IN 10s — ESCALATED TO BACKUP: ${backupGuardian?.name ?: "Aarav"}!",
                            fontSize = 12.sp,
                            color = AegisColors.SosRed,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (state.alertStatus == AlertStatus.RESPONDED) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFEF3C7))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "${state.respondingGuardianName ?: "Guardian"} tapped 'I am responding'. Note: Response ≠ Safety Confirmed.",
                            fontSize = 12.sp,
                            color = Color(0xFF92400E),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (state.alertStatus != AlertStatus.RESPONDED) {
                        Button(
                            onClick = {
                                val who = if (state.alertStatus == AlertStatus.BACKUP_ESCALATED) {
                                    backupGuardian?.name ?: "Aarav"
                                } else {
                                    primaryGuardian?.name ?: "Mum"
                                }
                                onAcknowledge(who)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AegisColors.WarnAmber)
                        ) {
                            Text("I am responding", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = onConfirmSafety,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AegisColors.SafeEmerald)
                    ) {
                        Text("Confirm Safety ✓", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Text(
                    text = "No active SOS right now. Shake 3 times or hold SOS on Home to preview Guardian War-Room.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AegisColors.TextMuted
                )
                if (state.alertStatus == AlertStatus.SAFETY_CONFIRMED || state.alertStatus == AlertStatus.CANCELLED) {
                    OutlinedButton(onClick = onResetIdle) {
                        Text("Reset Shield to Ready", color = AegisColors.PrimaryNavy)
                    }
                }
            }
        }

        // Simulated SOS Dispatch & Trail
        if (state.simulatedSmsText.isNotBlank() || state.locationTrail.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AegisColors.SurfaceCard)
                    .border(1.dp, AegisColors.BorderSubtle, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("SOS Dispatch & Real Contact Actions", style = MaterialTheme.typography.titleMedium)
                if (state.smsDeliveryStatus.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (state.smsDeliveryStatus.contains("✓")) AegisColors.MintCardBg
                                else Color(0xFFFEF3C7)
                            )
                            .padding(8.dp)
                    ) {
                        Text(
                            text = state.smsDeliveryStatus,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (state.smsDeliveryStatus.contains("✓")) AegisColors.MintIcon else Color(0xFF92400E)
                        )
                    }
                }
                if (state.simulatedSmsText.isNotBlank()) {
                    Text(
                        text = state.simulatedSmsText,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = AegisColors.TextSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White)
                            .padding(10.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        val realContact = SmsDispatcher.firstRealContact(state.contacts) ?: primaryGuardian
                        OutlinedButton(
                            onClick = {
                                val target = realContact?.phone ?: ""
                                if (target.isNotBlank()) {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$target"))) }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Call", fontSize = 11.sp, color = AegisColors.SosRed)
                        }
                        OutlinedButton(
                            onClick = {
                                val target = realContact?.phone ?: ""
                                SmsDispatcher.openSmsComposer(context, target, state.simulatedSmsText)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Send SMS", fontSize = 11.sp, color = AegisColors.PrimaryNavy)
                        }
                        OutlinedButton(
                            onClick = {
                                val target = realContact?.phone ?: ""
                                val opened = SmsDispatcher.openWhatsAppMessage(context, target, state.simulatedSmsText)
                                if (!opened) {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, state.simulatedSmsText)
                                    }
                                    runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share SOS Alert")) }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("WhatsApp", fontSize = 11.sp, color = AegisColors.MintIcon)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val target = SmsDispatcher.firstRealContact(state.contacts) ?: primaryGuardian
                            AegisNotificationHelper.showPrototypeAlertNotification(
                                context = context,
                                recipientName = target?.name ?: "Trusted Contact",
                                isDuress = state.alertStatus == AlertStatus.DURESS_COERCED
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Trigger Phone Notification Preview (Self-Test)", fontSize = 12.sp, color = AegisColors.PrimaryNavy)
                    }
                }
                val latest = state.locationTrail.lastOrNull()
                if (latest != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=${latest.lat},${latest.lng}")))
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Open Maps Pin", fontSize = 12.sp, color = AegisColors.PrimaryNavy)
                        }
                        if (state.trackingUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(state.trackingUrl))) }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Live Web Map", fontSize = 12.sp, color = AegisColors.MintIcon)
                            }
                        }
                    }
                    state.locationTrail.reversed().take(3).forEach { pt ->
                        val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(pt.timestampMs))
                        Text("• [$ts] ${pt.label}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = AegisColors.TextMuted)
                    }
                }
            }
        }

        // Attached Medical ID & Audio Clip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AegisColors.LavenderCardBg.copy(alpha = 0.55f))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Medical Brief & Audio Evidence", style = MaterialTheme.typography.titleMedium)
            Text("Blood: ${state.medicalNotes.bloodGroup} • Allergies: ${state.medicalNotes.allergies}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text("Meds: ${state.medicalNotes.medications}", fontSize = 12.sp, color = AegisColors.TextSecondary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when {
                        state.isRecordingEvidence -> "Recording 8s consent audio..."
                        state.audioClipPath != null -> "Consent Audio Clip Ready ✓"
                        else -> "Audio Clip: Pending SOS"
                    },
                    fontSize = 12.sp,
                    color = if (state.audioClipPath != null) AegisColors.MintIcon else AegisColors.TextMuted
                )
                if (state.audioClipPath != null) {
                    OutlinedButton(onClick = onToggleAudioPlayback) {
                        Text(if (state.isPlayingEvidence) "Stop Audio" else "Play Clip", fontSize = 12.sp, color = AegisColors.PrimaryNavy)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
