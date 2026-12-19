package com.aegis.safety.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Optional HTTP client syncing SOS alerts, 10-15s GPS updates, and journey check-ins
 * to the Node.js + Express live tracking backend (/alert, /location, /journey, /ack, /resolve).
 * Fails cleanly into local mode if backend is offline.
 */
class BackendSyncClient {

    suspend fun postAlert(
        hostIp: String,
        alertId: String,
        userName: String,
        status: AlertStatus,
        reason: String,
        scenario: TopScenario,
        point: LocationPoint,
        medical: MedicalNotes,
        contacts: List<TrustedContact>
    ): Boolean = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("alertId", alertId)
            put("userName", userName)
            put("status", status.name)
            put("reason", reason)
            put("scenario", scenario.fullTitle)
            put("lat", point.lat)
            put("lng", point.lng)
            put("locationLabel", point.label)
            put("batteryPct", point.batteryPct)
            put("medical", JSONObject().apply {
                put("bloodGroup", medical.bloodGroup)
                put("allergies", medical.allergies)
                put("medications", medical.medications)
                put("emergencyNote", medical.emergencyNote)
            })
            put("contacts", JSONArray().apply {
                contacts.forEach { c ->
                    put(JSONObject().apply {
                        put("name", c.name)
                        put("relation", c.relation)
                        put("phone", c.phone)
                        put("role", c.role.name)
                    })
                }
            })
        }
        postJson("http://$hostIp:3001/alert", body)
    }

    suspend fun postLocation(hostIp: String, alertId: String, point: LocationPoint): Boolean =
        withContext(Dispatchers.IO) {
            val body = JSONObject().apply {
                put("alertId", alertId)
                put("lat", point.lat)
                put("lng", point.lng)
                put("label", point.label)
                put("batteryPct", point.batteryPct)
            }
            postJson("http://$hostIp:3001/location", body)
        }

    suspend fun postAck(hostIp: String, alertId: String, guardianName: String): Boolean =
        withContext(Dispatchers.IO) {
            val body = JSONObject().apply {
                put("alertId", alertId)
                put("guardianName", guardianName)
            }
            postJson("http://$hostIp:3001/ack", body)
        }

    suspend fun postResolve(hostIp: String, alertId: String, status: String): Boolean =
        withContext(Dispatchers.IO) {
            val body = JSONObject().apply {
                put("alertId", alertId)
                put("status", status)
            }
            postJson("http://$hostIp:3001/resolve", body)
        }

    private fun postJson(urlStr: String, body: JSONObject): Boolean {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 1800
                readTimeout = 1800
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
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
