/* Copyright (C) 2026 Kuldeep Kumar Yadav. Licensed under GPL-3.0-or-later. */
package com.shub39.grit.app

import android.content.Intent
import android.os.Bundle
import io.github.jan.supabase.handleDeeplinks
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity
import com.shub39.grit.shared.ui.theme.GritTheme

class AccountActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NexusSupabase.client.handleDeeplinks(intent)
        setContent {
            GritTheme {
                NexusAuthScreen(
                allowGuest = false,
                onAuthenticated = { finish() },
                    onGuest = { finish() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        NexusSupabase.client.handleDeeplinks(intent)
    }
}
