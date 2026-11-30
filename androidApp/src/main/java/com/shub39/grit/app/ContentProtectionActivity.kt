/* Copyright (C) 2026 Kuldeep Kumar Yadav. Licensed under GPL-3.0-or-later. */
package com.shub39.grit.app

import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.shub39.grit.core.data.ContentFilterBlocklist
import com.shub39.grit.core.data.ContentProtectionVpnService
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

class ContentProtectionActivity : ComponentActivity() {
    private val activeState = mutableStateOf(false)
    private val countState = mutableStateOf(0)
    private val commitmentEndState = mutableStateOf(0L)

    private val vpnPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                startProtectionService()
                activeState.value = true
            } else {
                activeState.value = false
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val scope = rememberCoroutineScope()
            var isUpdating by remember { mutableStateOf(false) }
            var message by remember { mutableStateOf("Download the protection list before turning protection on.") }
            var downloadedCount by countState
            var isActive by activeState
            var commitmentEnd by commitmentEndState
            var remainingMillis by remember { mutableStateOf(0L) }
            var showEmergencyOverride by remember { mutableStateOf(false) }
            var showCommitmentConfirmation by remember { mutableStateOf(false) }
            var emergencyPhrase by rememberSaveable { mutableStateOf("") }
            val commitmentActive = commitmentEnd > System.currentTimeMillis()

            LaunchedEffect(commitmentEnd) {
                while (commitmentEnd > 0L) {
                    remainingMillis = (commitmentEnd - System.currentTimeMillis()).coerceAtLeast(0L)
                    if (remainingMillis == 0L) {
                        getSharedPreferences(ContentProtectionVpnService.PREFERENCES_NAME, MODE_PRIVATE)
                            .edit().remove("commitment_end_epoch_ms").apply()
                        commitmentEnd = 0L
                        break
                    }
                    delay(1000)
                }
            }

            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Content Protection", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(12.dp))
                Text("Block many known adult website domains on this phone. Protection uses an on-device list and Android local VPN permission.", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(16.dp))
                Text(if (isActive) "Protection is active on this device." else message, style = MaterialTheme.typography.bodyMedium)
                if (commitmentActive) {
                    val totalSeconds = remainingMillis / 1000L
                    Text(
                        "24-hour commitment active. Time remaining: %02d:%02d:%02d".format(
                            totalSeconds / 3600L,
                            (totalSeconds % 3600L) / 60L,
                            totalSeconds % 60L,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        "Protection cannot be turned off from this screen until the commitment ends.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Button(onClick = { showEmergencyOverride = true }) {
                        Text("Emergency override")
                    }
                }
                if (isActive && !commitmentActive) {
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { showCommitmentConfirmation = true }) {
                        Text("Start 24-hour commitment")
                    }
                }
                if (downloadedCount > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text(downloadedCount.toString() + " domains are ready on this device.")
                }
                Spacer(Modifier.height(20.dp))
                Button(enabled = !isUpdating, onClick = {
                    scope.launch {
                        isUpdating = true
                        message = "Downloading the latest protection list…"
                        runCatching { ContentFilterBlocklist.update(this@ContentProtectionActivity) }
                            .onSuccess {
                                downloadedCount = it.blockedDomainCount
                                message = "The protection list is ready."
                            }
                            .onFailure { message = "The list could not be updated. Check your internet connection and try again." }
                        isUpdating = false
                    }
                }) { Text(if (isUpdating) "Updating…" else "Update protection list") }
                Spacer(Modifier.height(8.dp))
                Button(enabled = !isUpdating && !isActive, onClick = {
                    if (!ContentFilterBlocklist.hasDownloadedList(this@ContentProtectionActivity)) {
                        message = "Please download the protection list first."
                    } else {
                        val permissionIntent = VpnService.prepare(this@ContentProtectionActivity)
                        if (permissionIntent == null) {
                            startProtectionService()
                            isActive = true
                            message = "Content Protection has been started."
                        } else vpnPermissionLauncher.launch(permissionIntent)
                    }
                }) { Text("Turn on protection") }
                Spacer(Modifier.height(8.dp))
                Button(enabled = isActive && !commitmentActive, onClick = {
                    stopService(Intent(this@ContentProtectionActivity, ContentProtectionVpnService::class.java))
                    isActive = false
                    message = "Content Protection has been turned off."
                }) { Text("Turn off protection") }
                Spacer(Modifier.height(20.dp))
                Text("Important: this version filters IPv4 UDP DNS requests only. Some apps and websites can bypass domain filtering using encrypted DNS, their own network connection, or other methods. It does not inspect images or videos. Only one VPN can be active at a time.", style = MaterialTheme.typography.bodySmall)
            }

            if (showCommitmentConfirmation) {
                AlertDialog(
                    onDismissRequest = { showCommitmentConfirmation = false },
                    title = { Text("Start a 24-hour commitment?") },
                    text = {
                        Text("Content Protection will remain on for the next 24 hours. You can end it early only through the emergency override. This commitment is stored on this phone and does not require an account.")
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showCommitmentConfirmation = false
                                val preferences = getSharedPreferences(
                                    ContentProtectionVpnService.PREFERENCES_NAME,
                                    MODE_PRIVATE,
                                )
                                if (!preferences.getBoolean(ContentProtectionVpnService.PREFERENCE_ACTIVE, false)) {
                                    message = "Turn on Content Protection before starting a commitment."
                                } else {
                                    val end = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
                                    preferences.edit().putLong("commitment_end_epoch_ms", end).apply()
                                    commitmentEnd = end
                                    message = "Your 24-hour commitment has started."
                                }
                            },
                        ) { Text("Confirm and start") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showCommitmentConfirmation = false }) { Text("Not now") }
                    },
                )
            }

            if (showEmergencyOverride) {
                AlertDialog(
                    onDismissRequest = { showEmergencyOverride = false },
                    title = { Text("Emergency override") },
                    text = {
                        Column {
                            Text("This ends your 24-hour commitment and turns Content Protection off. Only continue if you genuinely need to.")
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = emergencyPhrase,
                                onValueChange = { emergencyPhrase = it },
                                label = { Text("Type END FOCUS") },
                                singleLine = true,
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(
                            enabled = emergencyPhrase == "END FOCUS",
                            onClick = {
                                getSharedPreferences(ContentProtectionVpnService.PREFERENCES_NAME, MODE_PRIVATE)
                                    .edit().remove("commitment_end_epoch_ms").apply()
                                commitmentEnd = 0L
                                stopService(Intent(this@ContentProtectionActivity, ContentProtectionVpnService::class.java))
                                isActive = false
                                message = "The commitment has ended and Content Protection is off."
                                emergencyPhrase = ""
                                showEmergencyOverride = false
                            },
                        ) { Text("End commitment") }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            emergencyPhrase = ""
                            showEmergencyOverride = false
                        }) { Text("Keep protection on") }
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshProtectionStatus()
    }

    private fun refreshProtectionStatus() {
        val preferences = getSharedPreferences(ContentProtectionVpnService.PREFERENCES_NAME, MODE_PRIVATE)
        activeState.value = preferences.getBoolean(ContentProtectionVpnService.PREFERENCE_ACTIVE, false)
        countState.value = ContentFilterBlocklist.getDownloadedDomainCount(this)
        commitmentEndState.value = preferences.getLong("commitment_end_epoch_ms", 0L)
        if (
            commitmentEndState.value > System.currentTimeMillis() &&
            !activeState.value &&
            ContentFilterBlocklist.hasDownloadedList(this) &&
            VpnService.prepare(this) == null
        ) {
            startProtectionService()
            activeState.value = true
        }
    }

    private fun startProtectionService() {
        ContextCompat.startForegroundService(this, Intent(this, ContentProtectionVpnService::class.java).setAction(ContentProtectionVpnService.ACTION_START))
    }
}