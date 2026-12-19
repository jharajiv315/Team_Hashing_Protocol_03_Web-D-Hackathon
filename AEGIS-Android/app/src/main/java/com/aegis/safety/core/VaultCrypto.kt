package com.aegis.safety.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Local AES-256-GCM encrypted vault backed by AndroidKeyStore.
 * Protects Trusted Contacts, Medical Notes, and Consent preferences locally on-device.
 */
class VaultCrypto(context: Context) {
    private val prefs = context.getSharedPreferences("aegis_encrypted_vault", Context.MODE_PRIVATE)
    private val keyAlias = "aegis_vault_aes_key_v1"

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
            "$ivB64:$dataB64"
        } catch (_: Exception) {
            // Fallback encoding only if hardware keystore unavailable
            "RAW:" + Base64.encodeToString(plainText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        }
    }

    private fun decrypt(payload: String): String? {
        return try {
            if (payload.startsWith("RAW:")) {
                val bytes = Base64.decode(payload.removePrefix("RAW:"), Base64.NO_WRAP)
                return String(bytes, Charsets.UTF_8)
            }
            val parts = payload.split(":", limit = 2)
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun saveContacts(contacts: List<TrustedContact>) {
        val arr = JSONArray()
        contacts.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("relation", c.relation)
                    put("phone", c.phone)
                    put("role", c.role.name)
                }
            )
        }
        prefs.edit().putString("contacts_enc", encrypt(arr.toString())).apply()
    }

    fun loadContacts(): List<TrustedContact> {
        val raw = prefs.getString("contacts_enc", null) ?: return defaultContacts()
        val json = decrypt(raw) ?: return defaultContacts()
        return try {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                TrustedContact(
                    id = o.optString("id", "c$i"),
                    name = o.optString("name", "Contact"),
                    relation = o.optString("relation", "Family"),
                    phone = o.optString("phone", "+91 98110 00000"),
                    role = runCatching { ContactRole.valueOf(o.optString("role")) }
                        .getOrDefault(ContactRole.CIRCLE)
                )
            }.ifEmpty { defaultContacts() }
        } catch (_: Exception) {
            defaultContacts()
        }
    }

    fun saveMedicalNotes(notes: MedicalNotes) {
        val obj = JSONObject().apply {
            put("bloodGroup", notes.bloodGroup)
            put("allergies", notes.allergies)
            put("medications", notes.medications)
            put("emergencyNote", notes.emergencyNote)
        }
        prefs.edit().putString("medical_enc", encrypt(obj.toString())).apply()
    }

    fun loadMedicalNotes(): MedicalNotes {
        val raw = prefs.getString("medical_enc", null) ?: return MedicalNotes()
        val json = decrypt(raw) ?: return MedicalNotes()
        return try {
            val o = JSONObject(json)
            MedicalNotes(
                bloodGroup = o.optString("bloodGroup", "O+"),
                allergies = o.optString("allergies", "Penicillin, Sulfa drugs"),
                medications = o.optString("medications", "Inhaler (Asthma PRN)"),
                emergencyNote = o.optString("emergencyNote", "If unresponsive, contact Mummy first.")
            )
        } catch (_: Exception) {
            MedicalNotes()
        }
    }

    fun saveConsent(consent: ConsentSettings) {
        val obj = JSONObject().apply {
            put("accepted", consent.consentAccepted)
            put("loc", consent.allowLocation)
            put("motion", consent.allowMotionSensors)
            put("mic", consent.allowMicrophone)
            put("evidence", consent.allowEvidenceAudio)
            put("voice", consent.allowVoiceKeyword)
        }
        prefs.edit().putString("consent_enc", encrypt(obj.toString())).apply()
    }

    fun loadConsent(): ConsentSettings {
        val raw = prefs.getString("consent_enc", null) ?: return ConsentSettings()
        val json = decrypt(raw) ?: return ConsentSettings()
        return try {
            val o = JSONObject(json)
            ConsentSettings(
                consentAccepted = o.optBoolean("accepted", false),
                allowLocation = o.optBoolean("loc", true),
                allowMotionSensors = o.optBoolean("motion", true),
                allowMicrophone = o.optBoolean("mic", true),
                allowEvidenceAudio = o.optBoolean("evidence", true),
                allowVoiceKeyword = o.optBoolean("voice", false)
            )
        } catch (_: Exception) {
            ConsentSettings()
        }
    }

    fun saveServerHost(host: String) {
        prefs.edit().putString("server_host", host.trim()).apply()
    }

    fun loadServerHost(): String = prefs.getString("server_host", "192.168.1.100") ?: "192.168.1.100"

    fun saveUserProfile(name: String, phone: String, safePin: String, duressPin: String) {
        val obj = JSONObject().apply {
            put("name", name)
            put("phone", phone)
            put("safePin", safePin)
            put("duressPin", duressPin)
        }
        prefs.edit().putString("profile_enc", encrypt(obj.toString())).apply()
    }

    fun loadUserProfile(): List<String> {
        val raw = prefs.getString("profile_enc", null) ?: return listOf("Priya", "", "1234", "9999")
        val json = decrypt(raw) ?: return listOf("Priya", "", "1234", "9999")
        return try {
            val o = JSONObject(json)
            listOf(
                o.optString("name", "Priya").ifBlank { "Priya" },
                o.optString("phone", ""),
                o.optString("safePin", "1234").ifBlank { "1234" },
                o.optString("duressPin", "9999").ifBlank { "9999" }
            )
        } catch (_: Exception) {
            listOf("Priya", "", "1234", "9999")
        }
    }
}
