/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.nexuslife.app

import com.nexuslife.R

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

class ChargingFocusActivity : ComponentActivity() {
    private var isPinned by mutableStateOf(false)
    private var isCharging by mutableStateOf(false)
    private var statusMessage by mutableStateOf(
        "Connect your charger to use Charging Focus."
    )

    private val unplugReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_POWER_DISCONNECTED -> leaveFocusAndFinish()
                    Intent.ACTION_POWER_CONNECTED -> {
                        isCharging = true
                        statusMessage = "Your charger is connected. Start Focus Mode whenever you are ready."
                    }
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        getSharedPreferences("charging_focus_security", Context.MODE_PRIVATE)
            .edit().clear().apply()

        val batteryStatus = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        isCharging = (batteryStatus?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
        statusMessage =
            if (isCharging) {
                "Your charger is connected. Start Focus Mode whenever you are ready."
            } else {
                "Connect your charger to use Charging Focus."
            }

        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK

        ContextCompat.registerReceiver(
            this,
            unplugReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        refreshPinState()
        setContent {
            ChargingFocusScreen(
                isPinned = isPinned,
                isCharging = isCharging,
                statusMessage = statusMessage,
                onStartFocus = ::startFocus,
                onEndFocus = ::endFocus,
                onClose = { finish() },
                onEmergencyCall = {
                    startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:")))
                },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPinState()
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(unplugReceiver) }
        super.onDestroy()
    }

    private fun refreshPinState() {
        val manager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val state = manager.lockTaskModeState
        isPinned =
            state == ActivityManager.LOCK_TASK_MODE_PINNED ||
                state == ActivityManager.LOCK_TASK_MODE_LOCKED
        if (!isPinned && statusMessage.startsWith("Focus Mode is active")) {
            statusMessage = "Focus Mode has ended. You can start it again whenever you like."
        }
    }

    private fun startFocus() {
        if (!isCharging) {
            statusMessage = "Connect your charger before starting Focus Mode."
            return
        }
        try {
            startLockTask()
            refreshPinState()
            statusMessage =
                if (isPinned) {
                    "Focus Mode is active. To leave, use your phone's Android unpin gesture."
                } else {
                    "Android did not start screen pinning. Check that App pinning is enabled in your phone settings."
                }
        } catch (_: Exception) {
            statusMessage =
                "Screen pinning could not start. Enable App pinning in Android settings and try again."
        }
    }

    private fun endFocus() {
        runCatching { stopLockTask() }
        isPinned = false
        statusMessage = "Focus Mode has ended. Your phone is available again."
    }

    private fun leaveFocusAndFinish() {
        runCatching { stopLockTask() }
        finish()
    }
}

@Composable
private fun ChargingFocusScreen(
    isPinned: Boolean,
    isCharging: Boolean,
    statusMessage: String,
    onStartFocus: () -> Unit,
    onEndFocus: () -> Unit,
    onClose: () -> Unit,
    onEmergencyCall: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFF101820)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.charging_focus_artwork),
            contentDescription = "A peaceful devotional painting of Radha and Krishna",
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentScale = ContentScale.Crop,
        )
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = "Charging Focus", color = Color.White, fontSize = 26.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Let your phone rest while it charges. Take a quiet moment for yourself.",
                color = Color(0xFFE5E7EB),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = statusMessage,
                color = Color(0xFFE5E7EB),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(16.dp))
            if (!isCharging) {
                Button(
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                    ),
                ) { Text("Close") }
            } else if (isPinned) {
                Button(
                    onClick = onEndFocus,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                    ),
                ) { Text("End Focus Mode") }
            } else {
                Button(
                    onClick = onStartFocus,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                    ),
                ) { Text("Start Focus Mode") }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF34434D),
                        contentColor = Color.White,
                    ),
                ) { Text("Close Charging Focus") }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onEmergencyCall,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF34434D),
                    contentColor = Color.White,
                ),
            ) { Text("Emergency phone call") }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "This is voluntary screen pinning, not a full phone lock. You can leave using Android's unpin controls. No special permission is required.",
                color = Color(0xFFCBD5E1),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
