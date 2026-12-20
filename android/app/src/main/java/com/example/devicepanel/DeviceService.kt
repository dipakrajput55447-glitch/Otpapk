package com.example.devicepanel

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.UUID

class DeviceService : Service() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val client = OkHttpClient()
    private lateinit var deviceId: String

    override fun onCreate() {
        super.onCreate()
        val prefs = getSharedPreferences("panel", MODE_PRIVATE)
        deviceId = prefs.getString("deviceId", null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString("deviceId", it).apply()
        }
        startForeground(1, buildNotification())
        scope.launch { loop() }
    }

    private fun buildNotification(): Notification {
        val channelId = "panel"
        if (Build.VERSION.SDK_INT >= 26) {
            val cm = getSystemService(NotificationManager::class.java)
            if (cm.getNotificationChannel(channelId) == null) {
                cm.createNotificationChannel(
                    NotificationChannel(channelId, "Device Panel", NotificationManager.IMPORTANCE_LOW)
                )
            }
        }
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Device Panel")
            .setContentText("Connected")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setOngoing(true)
            .build()
    }

    private suspend fun loop() {
        val base = getSharedPreferences("panel", MODE_PRIVATE)
            .getString("backend", "") ?: ""
        if (base.isBlank()) return

        while (isActive) {
            try {
                val body = JSONObject(collectInfo()).toString()
                    .toRequestBody("application/json".toMediaType())
                client.newCall(
                    Request.Builder().url("$base/api/device/register").post(body).build()
                ).execute().close()

                val pollResp = client.newCall(
                    Request.Builder().url("$base/api/device/poll/$deviceId").build()
                ).execute()
                val pollBody = pollResp.body?.string() ?: "{}"
                pollResp.close()
                val lock = JSONObject(pollBody).optBoolean("lock", false)

                if (lock) {
                    val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                    val admin = ComponentName(this, AdminReceiver::class.java)
                    if (dpm.isAdminActive(admin)) {
                        dpm.lockNow()
                    }
                    client.newCall(
                        Request.Builder()
                            .url("$base/api/device/ack/$deviceId")
                            .post("{}".toRequestBody("application/json".toMediaType()))
                            .build()
                    ).execute().close()
                }
            } catch (_: Exception) {}
            delay(15000)
        }
    }

    private fun collectInfo(): Map<String, Any> {
        val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val battery = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val charging = bm.isCharging

        val simCount = try {
            if (Build.VERSION.SDK_INT >= 29) {
                val sm = getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager
                sm.activeSubscriptionInfoCount
            } else {
                @Suppress("DEPRECATION")
                (getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager).phoneCount
            }
        } catch (_: Exception) { 0 }

        val number = try {
            @Suppress("DEPRECATION", "MissingPermission")
            (getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager).line1Number ?: ""
        } catch (_: Exception) { "" }

        val ipLocal = try {
            NetworkInterface.getNetworkInterfaces().toList()
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { !it.isLoopbackAddress && it is Inet4Address }
                ?.hostAddress ?: ""
        } catch (_: Exception) { "" }

        return mapOf(
            "deviceId" to deviceId,
            "model" to "${Build.MANUFACTURER} ${Build.MODEL}",
            "androidVersion" to Build.VERSION.RELEASE,
            "phoneNumber" to number,
            "simCount" to simCount,
            "battery" to battery,
            "charging" to charging,
            "ipLocal" to ipLocal,
            "ipPublic" to ""
        )
    }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}
