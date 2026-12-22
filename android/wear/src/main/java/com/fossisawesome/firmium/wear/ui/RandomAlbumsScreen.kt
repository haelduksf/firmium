package com.fossisawesome.firmium.wear.ui

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.Text
import com.fossisawesome.firmium.data.model.Album
import com.fossisawesome.firmium.wear.FirmiumWearApplication

@Composable
fun RandomAlbumsScreen(app: FirmiumWearApplication, navController: NavController) {
    var refreshKey by remember { mutableIntStateOf(0) }
    val albums by produceState<UiState<List<Album>>>(UiState.Loading, refreshKey) {
        value = UiState.Loading
        value = try {
            UiState.Success(app.api.getRandomAlbums().distinctBy { it.id })
        } catch (e: Exception) {
            UiState.Error(e.message ?: "Failed to load")
        }
    }

    ScalingLazyColumn(modifier = Modifier.fillMaxSize()) {
        item { ListHeader { Text("Random Albums") } }
        item {
            Chip(
                onClick = { refreshKey++ },
                label = { Text("Shuffle again") },
                icon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                colors = ChipDefaults.secondaryChipColors(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        when (val state = albums) {
            is UiState.Loading -> item { CircularProgressIndicator() }
            is UiState.Error -> item { Text(state.message) }
            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    item { Text("No albums found") }
                }
                items(state.data, key = { it.id }) { album ->
                    Chip(
                        onClick = { navController.navigate("album/${album.id}") },
                        label = { Text(album.name, maxLines = 1, modifier = Modifier.basicMarquee()) },
                        secondaryLabel = { Text(album.artist, maxLines = 1, modifier = Modifier.basicMarquee()) },
                        icon = {
                            WatchCoverImage(
                                url = app.authManager.safeCoverArtUrl(album.coverArt, 64),
                                contentDescription = album.name,
                                size = 24.dp,
                            )
                        },
                        colors = ChipDefaults.secondaryChipColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
