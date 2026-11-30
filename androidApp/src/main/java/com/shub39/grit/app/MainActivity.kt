/*
 * Copyright (C) 2026  Shubham Gorai
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.shub39.grit.app

import android.os.Bundle
import io.github.jan.supabase.handleDeeplinks
import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.ComposeRuntimeFlags
import androidx.compose.runtime.ExperimentalComposeApi
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shub39.grit.billing.PaywallPage
import com.shub39.grit.core.interfaces.BiometricUtils
import com.shub39.grit.core.interfaces.SettingsDatastore
import com.shub39.grit.shared.ui.components.InitialLoading
import com.shub39.grit.shared.ui.navigation.GritNavDisplay
import com.shub39.grit.shared.ui.theme.GritTheme
import com.shub39.grit.shared.ui.viewmodel.MainViewModel
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.init
import org.koin.android.ext.android.inject
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : FragmentActivity() {
    private val mainViewModel: MainViewModel by viewModel()
    private val settingsDatastore: SettingsDatastore by inject()

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                Toast.makeText(
                    this,
                    "Allow notifications in app settings to receive Charging Focus reminders.",
                    Toast.LENGTH_LONG,
                ).show()
            }
        }

    @OptIn(ExperimentalComposeApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NexusSupabase.client.handleDeeplinks(intent)
        installSplashScreen()
        enableEdgeToEdge()

        ComposeRuntimeFlags.isLinkBufferComposerEnabled = true

        FileKit.init(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            lifecycleScope.launch {
                val permissionPreferences =
                    getSharedPreferences("charging_focus_permission", MODE_PRIVATE)
                settingsDatastore.getChargingFocusFlow().distinctUntilChanged().collect { enabled ->
                    if (!enabled) {
                        permissionPreferences.edit().putBoolean("asked", false).apply()
                    } else if (
                        ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) != PackageManager.PERMISSION_GRANTED &&
                        !permissionPreferences.getBoolean("asked", false)
                    ) {
                        permissionPreferences.edit().putBoolean("asked", true).apply()
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
        }

        setContent {
            val state by mainViewModel.state.collectAsStateWithLifecycle()

            var authReady by remember { mutableStateOf(false) }
            var isAuthenticated by remember { mutableStateOf(false) }
            var guestMode by remember { mutableStateOf(false) }
            var passwordResetRequired by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                NexusSupabase.client.auth.sessionStatus.collect { status ->
                    when (status::class.simpleName) {
                        "Authenticated" -> {
                            authReady = true
                            isAuthenticated = true
                            guestMode = false
                            passwordResetRequired = getSharedPreferences("nexus_life_auth", MODE_PRIVATE)
                                .getBoolean("password_reset_pending", false)
                        }
                        "NotAuthenticated", "NetworkError", "RefreshFailure" -> {
                            authReady = true
                            isAuthenticated = NexusSupabase.client.auth.currentSessionOrNull() != null
                        }
                    }
                }
            }

            var showContent by remember { mutableStateOf(false) }

            LaunchedEffect(state.isAppUnlocked, state.isBiometricLockOn) {
                state.isBiometricLockOn?.let {
                    when {
                        !it || state.isAppUnlocked -> showContent = true
                        else -> {
                            showBiometricPrompt(
                                onSuccess = {
                                    mainViewModel.setAppUnlocked(true)
                                    showContent = true
                                },
                                onError = { errorCode, errString ->
                                    handleBiometricError(errorCode, errString) {
                                        showContent = true
                                    }
                                },
                            )
                        }
                    }
                }
            }

            if (showContent && !authReady) {
                GritTheme(theme = state.theme) { InitialLoading() }
            } else if (showContent && isAuthenticated && passwordResetRequired) {
                GritTheme(theme = state.theme) {
                    NexusPasswordResetScreen(
                        onPasswordUpdated = {
                            passwordResetRequired = false
                            isAuthenticated = true
                        },
                    )
                }
            } else if (showContent && (isAuthenticated || guestMode)) {
                GritNavDisplay(
                    paywall = { isPlusUser, onDismissRequest ->
                        PaywallPage(isPlusUser = isPlusUser, onDismissRequest = onDismissRequest)
                    },
                    onOpenContentProtection = {
                        startActivity(Intent(this@MainActivity, ContentProtectionActivity::class.java))
                    },
                    onOpenAccount = {
                        startActivity(Intent(this@MainActivity, AccountActivity::class.java))
                    },
                    onOpenTrustedCommitment = {
                        startActivity(Intent(this@MainActivity, TrustedCommitmentActivity::class.java))
                    },
                )
            } else if (showContent) {
                GritTheme(theme = state.theme) {
                    NexusAuthScreen(
                        allowGuest = true,
                        onAuthenticated = {
                            isAuthenticated = true
                            guestMode = false
                        },
                        onGuest = { guestMode = true },
                    )
                }
            } else {
                GritTheme(theme = state.theme) { InitialLoading() }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        NexusSupabase.client.handleDeeplinks(intent)
    }

    private fun showBiometricPrompt(onSuccess: () -> Unit, onError: (Int, CharSequence) -> Unit) {
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt =
            BiometricPrompt(
                this,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(
                        result: BiometricPrompt.AuthenticationResult
                    ) {
                        super.onAuthenticationSucceeded(result)
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        super.onAuthenticationError(errorCode, errString)
                        onError(errorCode, errString)
                    }
                },
            )

        val biometricUtils by inject<BiometricUtils>()
        val promptInfo =
            BiometricPrompt.PromptInfo.Builder()
                .setTitle("Biometric Lock")
                .setAllowedAuthenticators(biometricUtils.getAuthenticators())
                .build()

        biometricPrompt.authenticate(promptInfo)
    }

    private fun handleBiometricError(
        errorCode: Int,
        errString: CharSequence,
        onComplete: () -> Unit,
    ) {
        when (errorCode) {
            BiometricPrompt.ERROR_USER_CANCELED,
            BiometricPrompt.ERROR_NEGATIVE_BUTTON,
            BiometricPrompt.ERROR_CANCELED -> {
                Toast.makeText(this, "Biometric Authentication Failed", Toast.LENGTH_SHORT).show()
                finish()
            }

            BiometricPrompt.ERROR_NO_BIOMETRICS,
            BiometricPrompt.ERROR_HW_NOT_PRESENT,
            BiometricPrompt.ERROR_HW_UNAVAILABLE -> {
                mainViewModel.setAppUnlocked(true)
                mainViewModel.setBiometricLock(false)

                Toast.makeText(this, "Biometric Authentication Failed", Toast.LENGTH_LONG).show()
                onComplete()
            }

            else -> {
                Toast.makeText(this, "Authentication error: $errString", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}
