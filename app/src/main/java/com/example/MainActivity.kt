package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.stringsFor
import com.example.core.preferences.UserPreferences
import com.example.notifications.NotificationHelper
import com.example.ui.navigation.JobTrackAppRoot
import com.example.ui.theme.JobTrackTheme

class MainActivity : ComponentActivity() {

    private var deepLinkJobId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLink(intent)

        val appContainer = (application as JobTrackApp).container

        setContent {
            val prefs by appContainer.preferencesManager.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = UserPreferences()
            )
            val strings = stringsFor(prefs.language)

            CompositionLocalProvider(LocalAppStrings provides strings) {
                JobTrackTheme(
                    themeMode = prefs.themeMode,
                    language = prefs.language
                ) {
                    JobTrackAppRoot(
                        container = appContainer,
                        language = prefs.language,
                        deepLinkJobId = deepLinkJobId,
                        onDeepLinkConsumed = { deepLinkJobId = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        val jobId = intent?.getLongExtra(NotificationHelper.EXTRA_NAV_JOB_ID, -1L) ?: -1L
        if (jobId > 0L) {
            deepLinkJobId = jobId
        }
    }
}
