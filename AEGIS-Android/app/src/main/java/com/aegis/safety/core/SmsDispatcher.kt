package com.aegis.safety.core

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat

/**
 * Dual-mode SMS Dispatcher:
 * - In usbAutoSms flavor (when SEND_SMS is declared & granted): automatically sends real SMS in background.
 * - Uses sendTextMessage() for single-segment messages and explicit RECEIVER_EXPORTED for Android 14+ callbacks.
 * - In playSafe flavor (no SEND_SMS so Play Protect never blocks): provides safe 1-tap SMS Composer & WhatsApp intents.
 */
object SmsDispatcher {

    private val blockedEmergencyNumbers = setOf("112", "100", "101", "102", "108", "911", "999", "1091", "181")
    private val placeholderNumbers = setOf("9811000001", "9811000002", "9811000003", "9811000000")

    fun firstRealContact(contacts: List<TrustedContact>): TrustedContact? {
        return contacts.firstOrNull { c ->
            val digits = c.phone.filter { it.isDigit() }
            val last10 = if (digits.length >= 10) digits.takeLast(10) else digits
            digits.isNotEmpty() && digits !in blockedEmergencyNumbers && last10 !in placeholderNumbers
        }
    }

    fun realContacts(contacts: List<TrustedContact>): List<TrustedContact> {
        return contacts.filter { c ->
            val digits = c.phone.filter { it.isDigit() }
            val last10 = if (digits.length >= 10) digits.takeLast(10) else digits
            digits.isNotEmpty() && digits !in blockedEmergencyNumbers && last10 !in placeholderNumbers
        }
    }

    fun hasAutoSmsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

    private fun resolveSmsManager(context: Context): SmsManager {
        val subId = SubscriptionManager.getDefaultSmsSubscriptionId()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val base = context.getSystemService(SmsManager::class.java)
            if (base != null && subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                base.createForSubscriptionId(subId)
            } else {
                base ?: @Suppress("DEPRECATION") SmsManager.getDefault()
            }
        } else {
            @Suppress("DEPRECATION")
            if (subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                SmsManager.getSmsManagerForSubscriptionId(subId)
            } else {
                SmsManager.getDefault()
            }
        }
    }

    fun tryAutoSendSmsIfPermitted(
        context: Context,
        contacts: List<TrustedContact>,
        message: String,
        onStatus: (contactName: String, phone: String, result: String, success: Boolean) -> Unit
    ): Boolean {
        if (!hasAutoSmsPermission(context)) return false

        val targets = realContacts(contacts)
        if (targets.isEmpty()) {
            onStatus(
                "Sample Contacts",
                "",
                "Add your friend's real phone number in Circle to auto-send SMS!",
                false
            )
            return true
        }

        val smsManager = resolveSmsManager(context)

        targets.forEachIndexed { idx, contact ->
            val rawClean = contact.phone.replace(Regex("[\\s\\-()]"), "")
            val withoutLeadingZero = if (rawClean.length == 11 && rawClean.startsWith("0")) {
                rawClean.substring(1)
            } else rawClean
            val cleanNumber = if (withoutLeadingZero.length == 10 && withoutLeadingZero.all(Char::isDigit)) {
                "+91$withoutLeadingZero"
            } else withoutLeadingZero
            val action = "com.aegis.safety.SMS_SENT_${System.currentTimeMillis()}_$idx"

            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    runCatching { context.applicationContext.unregisterReceiver(this) }
                    when (resultCode) {
                        Activity.RESULT_OK -> onStatus(contact.name, cleanNumber, "Auto-SMS Sent to ${contact.name} ✓", true)
                        SmsManager.RESULT_ERROR_GENERIC_FAILURE -> onStatus(contact.name, cleanNumber, "SMS failed (Check SIM/balance/default SMS SIM)", false)
                        SmsManager.RESULT_ERROR_NO_SERVICE -> onStatus(contact.name, cleanNumber, "SMS failed (No signal)", false)
                        else -> onStatus(contact.name, cleanNumber, "SMS failed (code $resultCode)", false)
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.applicationContext.registerReceiver(receiver, IntentFilter(action), Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.applicationContext.registerReceiver(receiver, IntentFilter(action))
            }

            runCatching {
                val parts = smsManager.divideMessage(message)
                val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                if (parts.size <= 1) {
                    val pi = PendingIntent.getBroadcast(
                        context.applicationContext,
                        (System.currentTimeMillis() % 100000).toInt() + idx * 10,
                        Intent(action).setPackage(context.packageName),
                        piFlags
                    )
                    smsManager.sendTextMessage(cleanNumber, null, message, pi, null)
                } else {
                    val sentIntents = ArrayList<PendingIntent>(parts.size)
                    for (pIdx in parts.indices) {
                        val pi = PendingIntent.getBroadcast(
                            context.applicationContext,
                            (System.currentTimeMillis() % 100000).toInt() + idx * 10 + pIdx,
                            Intent(action).setPackage(context.packageName),
                            piFlags
                        )
                        sentIntents.add(pi)
                    }
                    smsManager.sendMultipartTextMessage(cleanNumber, null, parts, sentIntents, null)
                }
            }.onFailure { err ->
                runCatching { context.applicationContext.unregisterReceiver(receiver) }
                onStatus(contact.name, cleanNumber, "SMS error: ${err.localizedMessage ?: "unknown"}", false)
            }
        }
        return true
    }

    fun openSmsComposer(context: Context, phone: String, message: String): Boolean {
        val clean = phone.replace(Regex("[\\s\\-()]"), "")
        val digits = clean.filter { it.isDigit() }
        if (digits in blockedEmergencyNumbers) return false

        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$clean")).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openWhatsAppMessage(context: Context, phone: String, message: String): Boolean {
        val digits = phone.filter { it.isDigit() }
        if (digits.isEmpty() || digits in blockedEmergencyNumbers) return false
        val intl = if (digits.length == 10) "91$digits" else digits
        val url = "https://wa.me/$intl?text=${Uri.encode(message)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
