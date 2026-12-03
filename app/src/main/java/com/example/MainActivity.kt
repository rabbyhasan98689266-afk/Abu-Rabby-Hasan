package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.AmoreViewModel
import com.example.ui.components.LiveLoveBackdrop
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.AlbumScreen
import com.example.ui.screens.LiveLoveScreen
import com.example.ui.screens.LoveSlideshowOverlay
import com.example.ui.screens.MusicScreen
import com.example.ui.theme.AmoreTheme
import com.example.ui.theme.BlushPink
import com.example.ui.theme.CrimsonRose
import kotlinx.coroutines.launch

const val ROUTE_ALBUM = "album"
const val ROUTE_MUSIC = "music"
const val ROUTE_LIVE_LOVE = "live_love"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AmoreTheme {
                AmoreRootApp()
            }
        }
    }
}

@Composable
fun AmoreRootApp(
    viewModel: AmoreViewModel = viewModel()
) {
    val memories by viewModel.filteredMemories.collectAsStateWithLifecycle()
    val allMemories by viewModel.memories.collectAsStateWithLifecycle()
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_ALBUM

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showSlideshow by remember { mutableStateOf(false) }

    val noPhotosMsg = stringResource(R.string.slideshow_no_photos)

    LaunchedEffect(snackbarMessage, playerState.errorMessage) {
        val msg = snackbarMessage ?: playerState.errorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val startSlideshowAction: () -> Unit = {
        if (allMemories.isEmpty()) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(noPhotosMsg)
            }
        } else {
            if (!playerState.isPlaying) {
                viewModel.togglePlayPause()
            }
            showSlideshow = true
        }
    }

    val tabs = remember {
        listOf(
            NavTab(
                route = ROUTE_ALBUM,
                labelRes = R.string.nav_album,
                selectedIcon = Icons.Filled.PhotoLibrary,
                unselectedIcon = Icons.Outlined.PhotoLibrary,
                testTag = "nav_tab_album"
            ),
            NavTab(
                route = ROUTE_MUSIC,
                labelRes = R.string.nav_music,
                selectedIcon = Icons.Filled.MusicNote,
                unselectedIcon = Icons.Outlined.MusicNote,
                testTag = "nav_tab_music"
            ),
            NavTab(
                route = ROUTE_LIVE_LOVE,
                labelRes = R.string.nav_live_love,
                selectedIcon = Icons.Filled.AutoAwesome,
                unselectedIcon = Icons.Outlined.AutoAwesome,
                testTag = "nav_tab_live_love"
            )
        )
    }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavRail) {
                        Column {
                            if (currentRoute != ROUTE_MUSIC) {
                                MiniPlayerBar(
                                    playerState = playerState,
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onNext = viewModel::playNext,
                                    onOpenMusicScreen = { navigateToTab(ROUTE_MUSIC) }
                                )
                            }
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                            ) {
                                tabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = CrimsonRose,
                                            selectedTextColor = BlushPink,
                                            indicatorColor = CrimsonRose.copy(alpha = 0.2f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // Ambient live love animation canvas across all screens
                    LiveLoveBackdrop(
                        style = settings.animationStyle,
                        intensity = settings.animationIntensity,
                        isMusicPlaying = playerState.isPlaying
                    )

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                tabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = CrimsonRose,
                                            selectedTextColor = BlushPink,
                                            indicatorColor = CrimsonRose.copy(alpha = 0.2f)
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            Box(modifier = Modifier.weight(1f)) {
                                NavHost(
                                    navController = navController,
                                    startDestination = ROUTE_ALBUM,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    composable(ROUTE_ALBUM) {
                                        AlbumScreen(
                                            memories = memories,
                                            totalMemoryCount = allMemories.size,
                                            totalSongCount = tracks.size,
                                            selectedCategory = selectedCategory,
                                            settings = settings,
                                            isMusicPlaying = playerState.isPlaying,
                                            onSelectCategory = viewModel::selectCategory,
                                            onAddPhotosFromStorage = viewModel::addPhotosFromStorage,
                                            onAddAudioFromStorage = viewModel::addAudioTracksFromStorage,
                                            onUpdateAlbumInfo = viewModel::updateAlbumInfo,
                                            onToggleMemoryFavorite = viewModel::toggleMemoryFavorite,
                                            onUpdateMemory = viewModel::updateMemory,
                                            onDeleteMemory = viewModel::deleteMemory,
                                            onStartSlideshow = startSlideshowAction
                                        )
                                    }

                                    composable(ROUTE_MUSIC) {
                                        MusicScreen(
                                            tracks = tracks,
                                            playerState = playerState,
                                            onPlayTrack = viewModel::playTrack,
                                            onTogglePlayPause = viewModel::togglePlayPause,
                                            onNext = viewModel::playNext,
                                            onPrevious = viewModel::playPrevious,
                                            onSeek = viewModel::seekTo,
                                            onToggleShuffle = viewModel::toggleShuffle,
                                            onToggleRepeatOne = viewModel::toggleRepeatOne,
                                            onToggleTrackFavorite = viewModel::toggleTrackFavorite,
                                            onUpdateTrackDetails = viewModel::updateTrackDetails,
                                            onDeleteTrack = viewModel::deleteTrack,
                                            onAddAudioFromStorage = viewModel::addAudioTracksFromStorage
                                        )
                                    }

                                    composable(ROUTE_LIVE_LOVE) {
                                        LiveLoveScreen(
                                            settings = settings,
                                            isMusicPlaying = playerState.isPlaying,
                                            onSelectAnimationStyle = viewModel::updateAnimationStyle,
                                            onChangeIntensity = viewModel::updateAnimationIntensity,
                                            onUpdateLiveBanner = viewModel::updateLiveBannerMessage,
                                            onStartSlideshow = startSlideshowAction
                                        )
                                    }
                                }
                            }

                            if (useNavRail && currentRoute != ROUTE_MUSIC) {
                                MiniPlayerBar(
                                    playerState = playerState,
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onNext = viewModel::playNext,
                                    onOpenMusicScreen = { navigateToTab(ROUTE_MUSIC) }
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showSlideshow,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            LoveSlideshowOverlay(
                memories = allMemories,
                settings = settings,
                playerState = playerState,
                onTogglePlayPause = viewModel::togglePlayPause,
                onNextTrack = viewModel::playNext,
                onExit = { showSlideshow = false }
            )
        }
    }
}
