package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.audio.MusicPlayerState
import com.example.data.local.AlbumMemoryEntity
import com.example.data.local.AmoreSettings
import com.example.ui.components.LiveEqualizerBars
import com.example.ui.components.LiveLoveBackdrop
import com.example.ui.theme.BlushPink
import com.example.ui.theme.CrimsonRose
import com.example.ui.theme.RoseGold
import java.io.File
import kotlinx.coroutines.delay

@Composable
fun LoveSlideshowOverlay(
    memories: List<AlbumMemoryEntity>,
    settings: AmoreSettings,
    playerState: MusicPlayerState,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)

    var currentIndex by remember(memories.size) { mutableIntStateOf(0) }

    LaunchedEffect(memories.size) {
        if (memories.size > 1) {
            while (true) {
                delay(5000L)
                currentIndex = (currentIndex + 1) % memories.size
            }
        }
    }

    val kenBurnsTransition = rememberInfiniteTransition(label = "ken_burns")
    val zoomScale by kenBurnsTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ken_burns_zoom"
    )

    val currentMemory = memories.getOrNull(currentIndex % memories.size.coerceAtLeast(1))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090205))
    ) {
        if (currentMemory != null) {
            Crossfade(
                targetState = currentMemory,
                animationSpec = tween(durationMillis = 900),
                label = "slideshow_photo"
            ) { memory ->
                AsyncImage(
                    model = File(memory.localImagePath),
                    contentDescription = memory.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(zoomScale)
                )
            }
        }

        // Romantic dark vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0E0308).copy(alpha = 0.65f),
                            Color.Transparent,
                            Color(0xFF0E0308).copy(alpha = 0.92f)
                        )
                    )
                )
        )

        // Live Love particle animation overlay
        LiveLoveBackdrop(
            style = settings.animationStyle,
            intensity = settings.animationIntensity,
            isMusicPlaying = playerState.isPlaying,
            interactiveTapBurst = true
        )

        // Top Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Surface(
                color = Color(0xFF280D1A).copy(alpha = 0.8f),
                shape = RoundedCornerShape(50),
                modifier = Modifier.border(
                    1.dp,
                    RoseGold.copy(alpha = 0.5f),
                    RoundedCornerShape(50)
                )
            ) {
                Text(
                    text = settings.liveBannerMessage,
                    style = MaterialTheme.typography.titleMedium,
                    color = RoseGold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            IconButton(
                onClick = onExit,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
                    .testTag("exit_slideshow_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.slideshow_exit_cd),
                    tint = Color.White
                )
            }
        }

        // Bottom Memory Caption + Music Control Pill
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(20.dp)
        ) {
            if (currentMemory != null) {
                Text(
                    text = currentMemory.category.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = RoseGold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = currentMemory.title,
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = currentMemory.note,
                    style = MaterialTheme.typography.bodyLarge,
                    color = BlushPink.copy(alpha = 0.92f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            playerState.currentTrack?.let { track ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF210B16).copy(alpha = 0.85f),
                    modifier = Modifier.border(
                        1.dp,
                        CrimsonRose.copy(alpha = 0.5f),
                        RoundedCornerShape(50)
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        LiveEqualizerBars(isPlaying = playerState.isPlaying, maxHeight = 14.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = onTogglePlayPause,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = stringResource(
                                    if (playerState.isPlaying) R.string.music_pause_cd else R.string.music_play_cd
                                ),
                                tint = CrimsonRose
                            )
                        }
                        IconButton(
                            onClick = onNextTrack,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = stringResource(R.string.music_next_cd),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
