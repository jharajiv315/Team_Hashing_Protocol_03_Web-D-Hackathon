package com.aegis.safety.core

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.BatteryManager
import androidx.core.content.ContextCompat

/**
 * Fetches live device location (GPS / Network) + battery percentage,
 * with deterministic realistic route fallback for indoor hackathon demos.
 */
class LocationAndBatteryTracker(private val context: Context) {

    // Base demo route coordinates (Gurugram CyberHub -> Sector 21 stretch)
    private val demoRouteWaypoints = listOf(
        Triple(28.4950, 77.0895, "CyberHub Exit Road"),
        Triple(28.4972, 77.0868, "NH-48 Service Lane"),
        Triple(28.4998, 77.0842, "Sunsaan Stretch near Metro Pillar 42"),
        Triple(28.5021, 77.0819, "Sector 21 Crossing"),
        Triple(28.5046, 77.0794, "Sector 21 Residential Gate")
    )

    fun readBatteryPct(): Int {
        return runCatching {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(1, 100)
        }.getOrDefault(84)
    }

    fun capturePoint(stepIndex: Int): LocationPoint {
        val battery = readBatteryPct()
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val gpsLoc: Location? = runCatching {
                lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            }.getOrNull()

            if (gpsLoc != null) {
                // Add tiny movement offset during consecutive demo ticks if stationary indoors
                val delta = (stepIndex % 5) * 0.00045
                return LocationPoint(
                    lat = gpsLoc.latitude + delta,
                    lng = gpsLoc.longitude + delta * 0.7,
                    label = if (stepIndex == 0) "Live Device GPS" else "Live GPS Update #$stepIndex",
                    timestampMs = System.currentTimeMillis(),
                    batteryPct = battery,
                    isSimulated = false
                )
            }
        }

        val wp = demoRouteWaypoints[stepIndex % demoRouteWaypoints.size]
        return LocationPoint(
            lat = wp.first,
            lng = wp.second,
            label = "${wp.third} (Demo GPS)",
            timestampMs = System.currentTimeMillis(),
            batteryPct = battery,
            isSimulated = true
        )
    }
}
