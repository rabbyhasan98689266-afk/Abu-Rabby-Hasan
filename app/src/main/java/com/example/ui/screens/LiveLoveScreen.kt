package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AmoreSettings
import com.example.data.local.LoveAnimationStyle
import com.example.ui.components.LiveLoveBackdrop
import com.example.ui.components.PulsingHeartEmblem
import com.example.ui.theme.BlushPink
import com.example.ui.theme.CrimsonRose
import com.example.ui.theme.RoseGold

@Composable
fun LiveLoveScreen(
    settings: AmoreSettings,
    isMusicPlaying: Boolean,
    onSelectAnimationStyle: (LoveAnimationStyle) -> Unit,
    onChangeIntensity: (Float) -> Unit,
    onUpdateLiveBanner: (String) -> Unit,
    onStartSlideshow: () -> Unit,
    modifier: Modifier = Modifier
) {
    var bannerDraft by remember(settings.liveBannerMessage) {
        mutableStateOf(settings.liveBannerMessage)
    }
    var tapCount by remember { mutableIntStateOf(0) }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
        ) {
            item {
                Text(
                    text = stringResource(R.string.live_stage_title),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.live_stage_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                // Interactive Live Heart Stage
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xFF180811),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .border(
                            width = 1.2.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(CrimsonRose, RoseGold)
                            ),
                            shape = RoundedCornerShape(28.dp)
                        )
                        .clip(RoundedCornerShape(28.dp))
                        .testTag("interactive_live_stage")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF3E1024),
                                        Color(0xFF14060D)
                                    )
                                )
                            )
                    ) {
                        LiveLoveBackdrop(
                            style = settings.animationStyle,
                            intensity = settings.animationIntensity,
                            isMusicPlaying = isMusicPlaying,
                            interactiveTapBurst = true,
                            onBurstSpawned = { tapCount++ }
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(20.dp)
                        ) {
                            PulsingHeartEmblem(isPlaying = isMusicPlaying, size = 56.dp)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = settings.liveBannerMessage,
                                style = MaterialTheme.typography.displayMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (tapCount == 0) {
                                    stringResource(R.string.live_tap_hint)
                                } else {
                                    "$tapCount love bursts showered"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = BlushPink
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Text(
                            text = "Animation Theme",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            StyleChip(
                                label = stringResource(R.string.live_style_hearts),
                                icon = Icons.Filled.Favorite,
                                selected = settings.animationStyle == LoveAnimationStyle.FLOATING_HEARTS,
                                onClick = { onSelectAnimationStyle(LoveAnimationStyle.FLOATING_HEARTS) },
                                modifier = Modifier.weight(1f).testTag("style_hearts_chip")
                            )
                            StyleChip(
                                label = stringResource(R.string.live_style_petals),
                                icon = Icons.Filled.LocalFlorist,
                                selected = settings.animationStyle == LoveAnimationStyle.CRIMSON_PETALS,
                                onClick = { onSelectAnimationStyle(LoveAnimationStyle.CRIMSON_PETALS) },
                                modifier = Modifier.weight(1f).testTag("style_petals_chip")
                            )
                            StyleChip(
                                label = stringResource(R.string.live_style_bokeh),
                                icon = Icons.Filled.AutoAwesome,
                                selected = settings.animationStyle == LoveAnimationStyle.ROSE_BOKEH,
                                onClick = { onSelectAnimationStyle(LoveAnimationStyle.ROSE_BOKEH) },
                                modifier = Modifier.weight(1f).testTag("style_bokeh_chip")
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.live_intensity_label),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${(settings.animationIntensity * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = RoseGold
                            )
                        }

                        Slider(
                            value = settings.animationIntensity,
                            onValueChange = onChangeIntensity,
                            valueRange = 0.25f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = RoseGold,
                                activeTrackColor = CrimsonRose,
                                inactiveTrackColor = MaterialTheme.colorScheme.outline
                            )
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.live_message_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = bannerDraft,
                                onValueChange = { bannerDraft = it },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onUpdateLiveBanner(bannerDraft) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Text(stringResource(R.string.action_save))
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = onStartSlideshow,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonRose,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("live_start_slideshow_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayCircle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.live_start_slideshow))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        },
        label = {
            Text(
                text = label,
                maxLines = 1
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = CrimsonRose.copy(alpha = 0.28f),
            selectedLabelColor = BlushPink,
            selectedLeadingIconColor = CrimsonRose
        ),
        modifier = modifier
    )
}
