package com.aegis.safety.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class IncomingRelayAlert(
    val id: String,
    val title: String,
    val message: String,
    val mapUrl: String
)

/**
 * Play-Protect-safe real-time alert delivery via HTTPS (ntfy.sh):
 * - Requires ONLY INTERNET permission (zero SEND_SMS Play Protect blocks).
 * - Normalizes any Indian/international number (+91 74981 08450, 07498108450, 7498108450)
 *   into a deterministic topic `aegis-sos-<last10digits>`.
 * - Friend receives an instant real Android notification on their phone (via AEGIS or ntfy app).
 */
object RemoteAlertRelay {

    private val blockedNumbers = setOf("112", "100", "101", "102", "108", "911", "999", "1091", "181")
    private val placeholderLast10 = setOf("9811000001", "9811000002", "9811000003", "9811000000")

    fun topicForPhone(phone: String): String? {
        val digits = phone.filter { it.isDigit() }
        if (digits.isEmpty() || digits in blockedNumbers) return null
        val last10 = if (digits.length >= 10) digits.takeLast(10) else digits
        if (last10.length < 8 || last10 in placeholderLast10) return null
        return "aegis-sos-$last10"
    }

    suspend fun publishAlertToContacts(
        contacts: List<TrustedContact>,
        senderName: String,
        message: String,
        mapUrl: String,
        isDuress: Boolean
    ): Pair<Int, List<String>> = withContext(Dispatchers.IO) {
        val sentNames = mutableListOf<String>()
        var successCount = 0

        contacts.forEach { contact ->
            val topic = topicForPhone(contact.phone) ?: return@forEach
            val ok = postJson(
                JSONObject().apply {
                    put("topic", topic)
                    put(
                        "title",
                        if (isDuress) "AEGIS DURESS • $senderName needs help!"
                        else "AEGIS ALERT • $senderName needs help!"
                    )
                    put("message", message)
                    put("priority", 5)
                    put("tags", JSONArray().put("rotating_light"))
                    put("click", mapUrl)
                    put(
                        "actions",
                        JSONArray().put(
                            JSONObject().apply {
                                put("action", "view")
                                put("label", "OPEN LINK")
                                put("url", mapUrl)
                            }
                        )
                    )
                }
            )
            if (ok) {
                successCount++
                sentNames.add(contact.name)
            }
        }
        Pair(successCount, sentNames)
    }

    suspend fun pollIncomingAlerts(
        myPhone: String,
        seenIds: MutableSet<String>
    ): List<IncomingRelayAlert> = withContext(Dispatchers.IO) {
        val topic = topicForPhone(myPhone) ?: return@withContext emptyList()
        val results = mutableListOf<IncomingRelayAlert>()
        runCatching {
            val url = URL("https://ntfy.sh/$topic/json?poll=1&since=90s")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4000
                readTimeout = 4000
            }
            if (conn.responseCode in 200..299) {
                BufferedReader(InputStreamReader(conn.inputStream)).use { reader ->
                    reader.forEachLine { line ->
                        if (line.isBlank()) return@forEachLine
                        runCatching {
                            val obj = JSONObject(line)
                            if (obj.optString("event") == "message") {
                                val id = obj.optString("id")
                                if (id.isNotBlank() && seenIds.add(id)) {
                                    results.add(
                                        IncomingRelayAlert(
                                            id = id,
                                            title = obj.optString("title", "AEGIS EMERGENCY"),
                                            message = obj.optString("message", ""),
                                            mapUrl = obj.optString("click", "https://maps.google.com/")
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
            conn.disconnect()
        }
        results
    }

    private fun postJson(body: JSONObject): Boolean {
        return try {
            val conn = (URL("https://ntfy.sh/").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 4500
                readTimeout = 4500
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
            }
            OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
            val code = conn.responseCode
            conn.disconnect()
            code in 200..299
        } catch (_: Exception) {
            false
        }
    }
}
