package com.example.devicepanel

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("panel", MODE_PRIVATE)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }

        val title = TextView(this).apply { text = "Device Panel"; textSize = 22f }
        val backendLabel = TextView(this).apply {
            text = "Backend URL (e.g. http://192.0.0.4:5000)"
            setPadding(0, 32, 0, 0)
        }
        val backendInput = EditText(this).apply {
            setText(prefs.getString("backend", ""))
        }
        val saveBtn = Button(this).apply { text = "Save & Connect" }
        val adminBtn = Button(this).apply { text = "Enable Device Admin (for lock)" }
        val status = TextView(this).apply { setPadding(0, 24, 0, 0) }

        saveBtn.setOnClickListener {
            val url = backendInput.text.toString().trim().trimEnd('/')
            prefs.edit().putString("backend", url).apply()
            val i = Intent(this, DeviceService::class.java)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
            status.text = "Service started. Reporting to $url"
        }

        adminBtn.setOnClickListener {
            val dpm = getSystemService(DevicePolicyManager::class.java)
            val admin = ComponentName(this, AdminReceiver::class.java)
            if (!dpm.isAdminActive(admin)) {
                val i = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                i.putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Required for screen lock feature"
                )
                startActivity(i)
            } else {
                status.text = "Admin already enabled."
            }
        }

        layout.addView(title)
        layout.addView(backendLabel)
        layout.addView(backendInput)
        layout.addView(saveBtn)
        layout.addView(adminBtn)
        layout.addView(status)
        setContentView(layout)

        permLauncher.launch(arrayOf(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_PHONE_NUMBERS,
            Manifest.permission.POST_NOTIFICATIONS
        ))
    }
}
