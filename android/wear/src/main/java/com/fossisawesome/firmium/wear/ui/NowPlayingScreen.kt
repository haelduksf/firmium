package com.fossisawesome.firmium.wear.ui

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import coil.compose.AsyncImage
import com.fossisawesome.firmium.audio.launchBluetoothAudioSettings
import com.fossisawesome.firmium.wear.FirmiumWearApplication
import kotlinx.coroutines.delay

private const val VOLUME_STEP = 0.05f
private const val VOLUME_OVERLAY_MS = 1500L

@Composable
fun NowPlayingScreen(app: FirmiumWearApplication) {
    val context = LocalContext.current
    val state by app.playbackController.state.collectAsState()
    val track = state.currentTrack
    val focusRequester = remember { FocusRequester() }
    var volumeFeedbackTick by remember { mutableIntStateOf(0) }
    var showVolumeOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(volumeFeedbackTick) {
        if (volumeFeedbackTick > 0) {
            showVolumeOverlay = true
            delay(VOLUME_OVERLAY_MS)
            showVolumeOverlay = false
        }
    }

    LaunchedEffect(track?.id) {
        if (track != null) focusRequester.requestFocus()
    }

    Scaffold(timeText = { TimeText() }) {
        if (track == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Nothing playing",
                    style = MaterialTheme.typography.title3,
                    textAlign = TextAlign.Center,
                )
            }
            return@Scaffold
        }

        val durationSec = state.trackDuration.takeIf { it > 0.0 } ?: track.duration.toDouble()
        val progress = if (durationSec > 0.0) {
            (state.currentPosition / durationSec).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }
        val coverUrl = app.authManager.safeCoverArtUrl(track.coverArt, 256)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onRotaryScrollEvent { event ->
                    val delta = if (event.verticalScrollPixels > 0f) VOLUME_STEP else -VOLUME_STEP
                    app.playbackController.setVolume((state.volume + delta).coerceIn(0f, 1f))
                    volumeFeedbackTick++
                    true
                }
                .focusRequester(focusRequester)
                .focusable(),
        ) {
            // Full-bleed blurred & dimmed album art backdrop.
            if (!coverUrl.isNullOrBlank()) {
                val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier.blur(12.dp)
                } else {
                    Modifier
                }
                AsyncImage(
                    model = coverUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.70f),
                                Color.Black.copy(alpha = 0.55f),
                                Color.Black.copy(alpha = 0.80f),
                            ),
                        ),
                    ),
            )

            // 3-slot Horologist-style layout: title/artist, transport + progress ring, footer actions.
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Spacer(Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.title3,
                        color = Color.White,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.basicMarquee(),
                    )
                    Text(
                        text = track.displayArtist ?: track.artist,
                        style = MaterialTheme.typography.caption1,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.basicMarquee(),
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { app.playbackController.skipToPrevious() },
                        colors = ButtonDefaults.secondaryButtonColors(
                            backgroundColor = Color.White.copy(alpha = 0.14f),
                        ),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous")
                    }

                    Box(
                        modifier = Modifier.size(66.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            progress = progress,
                            strokeWidth = 3.dp,
                            indicatorColor = MaterialTheme.colors.primary,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier.fillMaxSize(),
                        )
                        Button(
                            onClick = { app.playbackController.togglePlayPause() },
                            modifier = Modifier.size(54.dp),
                        ) {
                            Icon(
                                imageVector = if (state.playbackState == "playing") {
                                    Icons.Filled.Pause
                                } else {
                                    Icons.Filled.PlayArrow
                                },
                                contentDescription = if (state.playbackState == "playing") "Pause" else "Play",
                            )
                        }
                    }

                    Button(
                        onClick = { app.playbackController.skipToNext() },
                        colors = ButtonDefaults.secondaryButtonColors(
                            backgroundColor = Color.White.copy(alpha = 0.14f),
                        ),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Next")
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FooterIconButton(
                        icon = Icons.Filled.Shuffle,
                        label = "Shuffle",
                        active = state.shuffleEnabled,
                    ) { app.playbackController.toggleShuffle() }
                    FooterIconButton(
                        icon = Icons.Filled.Headphones,
                        label = "Audio output",
                        active = false,
                    ) { context.launchBluetoothAudioSettings() }
                    FooterIconButton(
                        icon = if (state.repeatMode == "one") Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                        label = "Repeat",
                        active = state.repeatMode != "none",
                    ) {
                        app.playbackController.setRepeatMode(
                            when (state.repeatMode) {
                                "none" -> "all"
                                "all" -> "one"
                                else -> "none"
                            },
                        )
                    }
                }
            }

            // Brief rotary-volume indicator pill near the top edge.
            AnimatedVisibility(
                visible = showVolumeOverlay,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 20.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .background(
                            color = Color.Black.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(50),
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = MaterialTheme.colors.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${(state.volume * 100).toInt()}%",
                        style = MaterialTheme.typography.caption2,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun FooterIconButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        colors = if (active) {
            ButtonDefaults.primaryButtonColors()
        } else {
            ButtonDefaults.secondaryButtonColors(backgroundColor = Color.White.copy(alpha = 0.14f))
        },
        modifier = Modifier.size(width = 40.dp, height = 34.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(18.dp),
        )
    }
}
