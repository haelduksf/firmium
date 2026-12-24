package com.fossisawesome.firmium.wear.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.dialog.Alert
import androidx.wear.compose.material.dialog.Dialog
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.fossisawesome.firmium.audio.launchBluetoothAudioSettings
import com.fossisawesome.firmium.wear.FirmiumWearApplication
import com.fossisawesome.firmium.wear.RemoteScreen
import com.fossisawesome.firmium.wear.WearPlaybackClient
import kotlinx.coroutines.flow.first

@Composable
fun WearNavGraph(client: WearPlaybackClient, openNowPlayingRequest: Int = 0) {
    val activityContext = LocalContext.current
    val app = activityContext.applicationContext as FirmiumWearApplication
    val showBluetoothPrompt by app.playbackController.bluetoothPromptVisible.collectAsState()

    // Resolve the persisted mode once before composing the nav host, so the app reopens into
    // whichever mode (standalone browse vs. remote-control) the user was last using.
    val startDestination by produceState<String?>(null) {
        value = if (app.watchPreferences.lastMode.first() == "remote") "remote" else "home"
    }
    val resolvedStart = startDestination
    if (resolvedStart == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val navController = rememberSwipeDismissableNavController()
    var handledOpenNowPlaying by remember { mutableIntStateOf(0) }
    LaunchedEffect(openNowPlayingRequest) {
        if (openNowPlayingRequest > handledOpenNowPlaying) {
            handledOpenNowPlaying = openNowPlayingRequest
            navController.navigate("nowPlaying") {
                launchSingleTop = true
            }
        }
    }

    // Persist the mode on every route change: "remote" route -> remote mode (also pausing any
    // active standalone playback so there's only one audio source); anything else -> standalone.
    val backStackEntry by navController.currentBackStackEntryAsState()
    LaunchedEffect(backStackEntry?.destination?.route) {
        when (val route = backStackEntry?.destination?.route) {
            null -> {}
            "remote" -> {
                app.watchPreferences.setLastMode("remote")
                if (app.playbackController.state.value.playbackState == "playing") {
                    app.playbackController.pause()
                }
            }
            else -> app.watchPreferences.setLastMode("standalone")
        }
    }

    SwipeDismissableNavHost(navController = navController, startDestination = resolvedStart) {
        composable("home") { HomeScreen(app, navController) }
        composable("artists") { ArtistListScreen(app, navController) }
        composable(
            "artist/{artistId}",
            arguments = listOf(navArgument("artistId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val artistId = backStackEntry.arguments?.getString("artistId") ?: return@composable
            ArtistDetailScreen(app, navController, artistId)
        }
        composable(
            "album/{albumId}",
            arguments = listOf(navArgument("albumId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val albumId = backStackEntry.arguments?.getString("albumId") ?: return@composable
            AlbumDetailScreen(app, navController, albumId)
        }
        composable("playlists") { PlaylistListScreen(app, navController) }
        composable("randomAlbums") { RandomAlbumsScreen(app, navController) }
        composable(
            "playlist/{playlistId}",
            arguments = listOf(navArgument("playlistId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val playlistId = backStackEntry.arguments?.getString("playlistId") ?: return@composable
            PlaylistDetailScreen(app, navController, playlistId)
        }
        composable("search") { SearchScreen(app, navController) }
        composable("downloads") { DownloadsScreen(app, navController) }
        composable("nowPlaying") { NowPlayingScreen(app) }
        composable("remote") { RemoteScreen(client) }
    }

    Dialog(
        showDialog = showBluetoothPrompt,
        onDismissRequest = { app.playbackController.dismissBluetoothPrompt() },
    ) {
        Alert(
            icon = {
                Icon(
                    imageVector = Icons.Filled.Headphones,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            },
            title = {
                Text(
                    text = "Connect headphones",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.title3,
                )
            },
            message = {
                Text(
                    text = "Pair or connect Bluetooth headphones for playback.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.caption2,
                )
            },
        ) {
            item {
                Chip(
                    onClick = {
                        app.playbackController.onBluetoothConnectLaunched()
                        activityContext.launchBluetoothAudioSettings()
                    },
                    label = { Text("Connect") },
                    icon = { Icon(Icons.Filled.Bluetooth, contentDescription = null) },
                    colors = ChipDefaults.primaryChipColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Chip(
                    onClick = { app.playbackController.playOnSpeaker() },
                    label = { Text("Play on speaker") },
                    icon = { Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null) },
                    colors = ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { app.playbackController.dismissBluetoothPrompt() },
                        colors = ButtonDefaults.secondaryButtonColors(),
                        modifier = Modifier.size(ButtonDefaults.SmallButtonSize),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel")
                    }
                }
            }
        }
    }
}
