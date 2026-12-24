package com.fossisawesome.firmium.wear

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.fossisawesome.firmium.wear.ui.WearNavGraph

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_NOW_PLAYING = "com.fossisawesome.firmium.wear.OPEN_NOW_PLAYING"
    }

    private lateinit var client: WearPlaybackClient
    private lateinit var authClient: WearAuthClient
    private lateinit var settingsClient: WearSettingsClient
    private var openNowPlayingRequest by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            consumeNowPlayingIntent(intent)
        }
        val app = application as FirmiumWearApplication
        client = WearPlaybackClient(applicationContext)
        authClient = WearAuthClient(applicationContext, app.secureStorage, app.authManager)
        settingsClient = WearSettingsClient(applicationContext, app.watchPreferences)

        setContent {
            FirmiumWearTheme {
                WearNavGraph(client, openNowPlayingRequest)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeNowPlayingIntent(intent)
    }

    private fun consumeNowPlayingIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_NOW_PLAYING, false) == true) {
            intent.removeExtra(EXTRA_OPEN_NOW_PLAYING)
            openNowPlayingRequest++
        }
    }

    // Only listen while the watch UI is visible — this is a foreground remote, not a service.
    override fun onStart() {
        super.onStart()
        client.start()
        authClient.start()
        settingsClient.start()
    }

    override fun onStop() {
        client.stop()
        authClient.stop()
        settingsClient.stop()
        super.onStop()
    }
}
