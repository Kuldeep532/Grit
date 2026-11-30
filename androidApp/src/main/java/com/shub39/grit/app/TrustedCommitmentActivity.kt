/* Copyright (C) 2026 Kuldeep Kumar Yadav. Licensed under GPL-3.0-or-later. */
package com.shub39.grit.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.activity.ComponentActivity
import com.shub39.grit.core.data.ContentProtectionVpnService
import com.shub39.grit.shared.ui.theme.GritTheme
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.security.SecureRandom
import java.time.Instant
import java.time.temporal.ChronoUnit

class TrustedCommitmentActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GritTheme {
                TrustedCommitmentScreen(
                    onOpenAccount = {
                        startActivity(Intent(this, AccountActivity::class.java))
                    },
                )
            }
        }
    }
}

@Serializable
private data class TrustedInviteRecord(
    val id: String,
    @SerialName("owner_user_id") val ownerUserId: String,
    @SerialName("invited_email") val invitedEmail: String,
    @SerialName("invite_code") val inviteCode: String,
    @SerialName("trusted_user_id") val trustedUserId: String? = null,
    val status: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("accepted_at") val acceptedAt: String? = null,
)

@Serializable
private data class TrustedInviteInsert(
    @SerialName("owner_user_id") val ownerUserId: String,
    @SerialName("invited_email") val invitedEmail: String,
    @SerialName("invite_code") val inviteCode: String,
)

@Serializable
private data class CommitmentRecord(
    val id: String,
    @SerialName("owner_user_id") val ownerUserId: String,
    @SerialName("trusted_invite_id") val trustedInviteId: String? = null,
    @SerialName("starts_at") val startsAt: String,
    @SerialName("ends_at") val endsAt: String,
    val status: String,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
private data class CommitmentInsert(
    @SerialName("owner_user_id") val ownerUserId: String,
    @SerialName("trusted_invite_id") val trustedInviteId: String? = null,
    @SerialName("starts_at") val startsAt: String,
    @SerialName("ends_at") val endsAt: String,
)

@Composable
private fun TrustedCommitmentScreen(onOpenAccount: () -> Unit) {
    val context = LocalContext.current
    val client = remember { NexusSupabase.client }
    val scope = rememberCoroutineScope()
    val auth = client.auth

    var userId by remember { mutableStateOf(auth.currentSessionOrNull()?.user?.id) }
    var userEmail by remember { mutableStateOf(auth.currentSessionOrNull()?.user?.email.orEmpty()) }
    var invites by remember { mutableStateOf<List<TrustedInviteRecord>>(emptyList()) }
    var commitments by remember { mutableStateOf<List<CommitmentRecord>>(emptyList()) }
    var inviteEmail by rememberSaveable { mutableStateOf("") }
    var acceptCode by rememberSaveable { mutableStateOf("") }
    var latestInviteCode by remember { mutableStateOf<String?>(null) }
    var activeEndMillis by remember { mutableStateOf<Long?>(null) }
    var remainingMillis by remember { mutableStateOf(0L) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var showStartConfirmation by remember { mutableStateOf(false) }

    suspend fun refreshData() {
        val session = auth.currentSessionOrNull()
        userId = session?.user?.id
        userEmail = session?.user?.email.orEmpty()
        if (userId == null) {
            invites = emptyList()
            commitments = emptyList()
            activeEndMillis = null
            return
        }

        invites = client.from("nexus_life_trusted_invites")
            .select()
            .decodeList<TrustedInviteRecord>()
        commitments = client.from("nexus_life_commitments")
            .select()
            .decodeList<CommitmentRecord>()

        val now = System.currentTimeMillis()
        val ownActive = commitments.firstOrNull {
            it.ownerUserId == userId && it.status == "active" &&
                runCatching { Instant.parse(it.endsAt).toEpochMilli() > now }.getOrDefault(false)
        }
        activeEndMillis = ownActive?.let { Instant.parse(it.endsAt).toEpochMilli() }
        val preferences = context.getSharedPreferences(
            ContentProtectionVpnService.PREFERENCES_NAME,
            android.content.Context.MODE_PRIVATE,
        )
        if (activeEndMillis != null) {
            preferences.edit().putLong("commitment_end_epoch_ms", activeEndMillis!!).apply()
        } else {
            preferences.edit().remove("commitment_end_epoch_ms").apply()
        }
    }

    LaunchedEffect(Unit) {
        loading = true
        runCatching { refreshData() }
            .onFailure { message = "We could not load your account information. Check your connection and refresh." }
        loading = false
    }

    LaunchedEffect(activeEndMillis) {
        while (activeEndMillis != null) {
            remainingMillis = (activeEndMillis!! - System.currentTimeMillis()).coerceAtLeast(0L)
            if (remainingMillis == 0L) break
            delay(1000)
        }
    }

    val ownedInvites = invites.filter { it.ownerUserId == userId }
    val pendingInvitesForMe = invites.filter {
        it.ownerUserId != userId && it.status == "pending" &&
            it.invitedEmail.equals(userEmail, ignoreCase = true)
    }
    val acceptedLinks = ownedInvites.filter { it.status == "accepted" }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Trusted Person", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Link someone you trust. They can view the status of your 24-hour commitment from their own Nexus Life account.",
            style = MaterialTheme.typography.bodyLarge,
        )

        if (userId == null) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Sign in to use Trusted Person and shared commitments.")
                    Button(onClick = onOpenAccount) { Text("Sign in or create account") }
                }
            }
        } else {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Invite a trusted person", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = inviteEmail,
                        onValueChange = { inviteEmail = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Their email address") },
                        singleLine = true,
                    )
                    Button(
                        enabled = !loading && inviteEmail.contains("@") &&
                            !inviteEmail.trim().equals(userEmail, ignoreCase = true),
                        onClick = {
                            scope.launch {
                                loading = true
                                message = null
                                val code = createTrustedInviteCode()
                                runCatching {
                                    client.from("nexus_life_trusted_invites").insert(
                                        TrustedInviteInsert(
                                            ownerUserId = userId!!,
                                            invitedEmail = inviteEmail.trim().lowercase(),
                                            inviteCode = code,
                                        )
                                    )
                                }.onSuccess {
                                    latestInviteCode = code
                                    inviteEmail = ""
                                    message = "Invitation created. Share the code with the person you trust."
                                    runCatching { refreshData() }
                                }.onFailure {
                                    message = "We could not create the invitation. Check the email address and try again."
                                }
                                loading = false
                            }
                        },
                    ) { Text("Create invitation") }

                    latestInviteCode?.let { code ->
                        Text("Invitation code: $code", style = MaterialTheme.typography.titleMedium)
                        TextButton(
                            onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Please join me as a trusted person in Nexus Life. Sign in using the email address I invited, open Settings, then Trusted Person and 24-hour Commitment. Accept the invitation shown there. Confirmation code: $code",
                                    )
                                }
                                context.startActivity(Intent.createChooser(share, "Share invitation"))
                            },
                        ) { Text("Share invitation") }
                    }
                }
            }

            if (pendingInvitesForMe.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Invitations for your account", style = MaterialTheme.typography.titleLarge)
                        pendingInvitesForMe.forEach { invite ->
                            Text("Invitation code: ${invite.inviteCode}")
                            Button(
                                enabled = !loading,
                                onClick = {
                                    scope.launch {
                                        loading = true
                                        runCatching {
                                            client.from("nexus_life_trusted_invites").update({
                                                set("status", "accepted")
                                                set("trusted_user_id", userId!!)
                                                set("accepted_at", Instant.now().toString())
                                            }) {
                                                filter { eq("id", invite.id) }
                                            }
                                        }.onSuccess {
                                            message = "You are now linked as a trusted person."
                                            runCatching { refreshData() }
                                        }.onFailure {
                                            message = "We could not accept this invitation. Please refresh and try again."
                                        }
                                        loading = false
                                    }
                                },
                            ) { Text("Accept invitation") }
                        }
                    }
                }
            }

            if (ownedInvites.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Your trusted people", style = MaterialTheme.typography.titleLarge)
                        ownedInvites.forEach { invite ->
                            Text(
                                text = "${invite.invitedEmail}: ${invite.status}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("24-hour commitment", style = MaterialTheme.typography.titleLarge)
                    if (activeEndMillis != null && remainingMillis > 0L) {
                        val totalSeconds = remainingMillis / 1000L
                        val hours = totalSeconds / 3600L
                        val minutes = (totalSeconds % 3600L) / 60L
                        val seconds = totalSeconds % 60L
                        Text("Your commitment is active.")
                        Text(
                            "Time remaining: %02d:%02d:%02d".format(hours, minutes, seconds),
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text("Content Protection cannot be turned off from the app until this commitment ends.")
                    } else {
                        Text(
                            "Starting a commitment requires Content Protection to be active. After you confirm, the app will keep the protection control enabled for 24 hours.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Button(
                            enabled = !loading,
                            onClick = { showStartConfirmation = true },
                        ) { Text("Start 24-hour commitment") }
                    }
                }
            }

            if (commitments.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Commitment activity", style = MaterialTheme.typography.titleLarge)
                        commitments.forEach { item ->
                            val endText = runCatching {
                                Instant.parse(item.endsAt).toString().replace("T", " ").substringBefore(".")
                            }.getOrDefault(item.endsAt)
                            val displayStatus = if (
                                item.status == "active" &&
                                runCatching { Instant.parse(item.endsAt).toEpochMilli() <= System.currentTimeMillis() }.getOrDefault(false)
                            ) "completed" else item.status
                            Text("${if (item.ownerUserId == userId) "Your commitment" else "Shared commitment"}: $displayStatus, ends $endText")
                        }
                    }
                }
            }
        }

        TextButton(
            enabled = !loading,
            onClick = {
                scope.launch {
                    loading = true
                    runCatching { refreshData() }
                        .onFailure { message = "We could not refresh your information. Please try again." }
                    loading = false
                }
            },
        ) { Text(if (loading) "Please wait…" else "Refresh") }

        message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

        Text(
            "Important: a commitment does not prevent Android from force-stopping or uninstalling the app. Device Owner setup is required for stronger device-level enforcement.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (showStartConfirmation) {
        AlertDialog(
            onDismissRequest = { showStartConfirmation = false },
            title = { Text("Start a 24-hour commitment?") },
            text = {
                Text(
                    "You are choosing to keep Content Protection enabled for the next 24 hours. You can use the emergency override from Content Protection if you genuinely need to end it early.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showStartConfirmation = false
                        scope.launch {
                            loading = true
                            message = null
                            val preferences = context.getSharedPreferences(
                                ContentProtectionVpnService.PREFERENCES_NAME,
                                android.content.Context.MODE_PRIVATE,
                            )
                            val protectionActive = preferences.getBoolean(
                                ContentProtectionVpnService.PREFERENCE_ACTIVE,
                                false,
                            )
                            if (!protectionActive) {
                                message = "Turn on Content Protection before starting a commitment."
                                loading = false
                                return@launch
                            }

                            val currentUserId = userId
                            if (currentUserId == null) {
                                message = "Please sign in before starting a commitment."
                                loading = false
                                return@launch
                            }

                            runCatching {
                                val now = Instant.now().truncatedTo(ChronoUnit.MICROS)
                                val existing = commitments.firstOrNull {
                                    it.ownerUserId == currentUserId && it.status == "active"
                                }
                                if (existing != null && Instant.parse(existing.endsAt).isAfter(now)) {
                                    throw IllegalStateException("A commitment is already active")
                                }
                                if (existing != null) {
                                    client.from("nexus_life_commitments").update({
                                        set("status", "completed")
                                    }) {
                                        filter { eq("id", existing.id) }
                                    }
                                }
                                val trustedLink = acceptedLinks.firstOrNull()
                                val end = now.plus(24, ChronoUnit.HOURS)
                                client.from("nexus_life_commitments").insert(
                                    CommitmentInsert(
                                        ownerUserId = currentUserId,
                                        trustedInviteId = trustedLink?.id,
                                        startsAt = now.toString(),
                                        endsAt = end.toString(),
                                    )
                                )
                                preferences.edit()
                                    .putLong("commitment_end_epoch_ms", end.toEpochMilli())
                                    .apply()
                            }.onSuccess {
                                message = "Your 24-hour commitment has started."
                                runCatching { refreshData() }
                            }.onFailure {
                                message = "We could not start the commitment. Refresh the screen and try again."
                            }
                            loading = false
                        }
                    },
                ) { Text("Confirm and start") }
            },
            dismissButton = {
                TextButton(onClick = { showStartConfirmation = false }) { Text("Not now") }
            },
        )
    }
}

private fun createTrustedInviteCode(): String {
    val characters = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val random = SecureRandom()
    return buildString {
        repeat(16) { append(characters[random.nextInt(characters.length)]) }
    }
}
