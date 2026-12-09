package com.dhun.music.ui.nav

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dhun.music.ui.components.MiniPlayer
import com.dhun.music.ui.components.rememberVm
import com.dhun.music.ui.screens.AccountScreen
import com.dhun.music.ui.screens.AlbumScreen
import com.dhun.music.ui.screens.ArtistScreen
import com.dhun.music.ui.screens.BackupScreen
import com.dhun.music.ui.screens.DeveloperScreen
import com.dhun.music.ui.screens.DownloadsScreen
import com.dhun.music.ui.screens.EqualizerScreen
import com.dhun.music.ui.screens.ExploreScreen
import com.dhun.music.ui.screens.FullscreenLyricsScreen
import com.dhun.music.ui.screens.HomeScreen
import com.dhun.music.ui.screens.LIKED_PLAYLIST_ID
import com.dhun.music.ui.screens.LibraryScreen
import com.dhun.music.ui.screens.PlaylistScreen
import com.dhun.music.ui.screens.PlayerScreen
import com.dhun.music.ui.screens.RadioScreen
import com.dhun.music.ui.screens.SearchScreen
import com.dhun.music.ui.screens.SettingsScreen
import com.dhun.music.ui.screens.SourcesScreen
import com.dhun.music.ui.screens.StorageScreen
import com.dhun.music.ui.theme.NovaTheme
import com.dhun.music.ui.theme.NovaVisualMode
import com.dhun.music.ui.theme.accentColor
import com.dhun.music.vm.HomeViewModel
import com.dhun.music.vm.LibraryViewModel
import com.dhun.music.vm.PlayerViewModel
import com.dhun.music.vm.SearchViewModel
import com.dhun.music.vm.SettingsViewModel

private val tabRoutes = listOf("home", "explore", "radio", "library", "search")

@Composable
fun DhunRoot() {
    val context = LocalContext.current
    val navController = rememberNavController()

    val homeVm = rememberVm<HomeViewModel>()
    val searchVm = rememberVm<SearchViewModel>()
    val libraryVm = rememberVm<LibraryViewModel>()
    val playerVm = rememberVm<PlayerViewModel>()
    val settingsVm = rememberVm<SettingsViewModel>()

    val playerState by playerVm.state.collectAsStateWithLifecycle()
    val settingsState by settingsVm.state.collectAsStateWithLifecycle()

    val darkTheme = when (settingsState.themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val visualMode = NovaVisualMode.from(settingsState.visualMode)
    val accent = accentColor(settingsState.accentId)

    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val showTabs = route in tabRoutes

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }
    val audioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        val audioGranted = ContextCompat.checkSelfPermission(
            context,
            audioPermission
        ) == PackageManager.PERMISSION_GRANTED
        if (!audioGranted) audioLauncher.launch(audioPermission)
    }

    NovaTheme(darkTheme = darkTheme, visualMode = visualMode, accent = accent) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                Column {
                    if (route != "player" && playerState.currentTrack != null) {
                        MiniPlayer(
                            state = playerState,
                            onOpen = { navController.navigate("player") },
                            onToggle = playerVm::toggle,
                            onNext = playerVm::next
                        )
                    }
                    if (showTabs) {
                        FloatingNavBar(
                            currentRoute = route,
                            onTab = { navController.switchTab(it) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = "home",
                modifier = Modifier.padding(innerPadding)
            ) {
                composable("home") {
                    HomeScreen(
                        vm = homeVm,
                        player = playerVm,
                        lib = libraryVm,
                        blurPercent = settingsState.blurPercent,
                        onOpenSettings = { navController.navigate("settings") },
                        onOpenSearch = { navController.switchTab("search") },
                        onOpenDownloads = { navController.navigate("downloads") }
                    )
                }
                composable("explore") {
                    ExploreScreen(
                        player = playerVm,
                        onOpenSearch = { navController.switchTab("search") }
                    )
                }
                composable("radio") {
                    RadioScreen(player = playerVm, lib = libraryVm)
                }
                composable("search") {
                    SearchScreen(vm = searchVm, player = playerVm, lib = libraryVm)
                }
                composable("library") {
                    LibraryScreen(
                        lib = libraryVm,
                        player = playerVm,
                        onOpenLiked = { navController.navigate("playlist/$LIKED_PLAYLIST_ID") },
                        onOpenPlaylist = { id -> navController.navigate("playlist/$id") },
                        onOpenDownloads = { navController.navigate("downloads") },
                        onOpenAccount = { navController.navigate("account") }
                    )
                }
                composable("downloads") {
                    DownloadsScreen(
                        player = playerVm,
                        lib = libraryVm,
                        onBack = { navController.popBackStack() },
                        showBack = false
                    )
                }
                composable("settings") {
                    SettingsScreen(
                        vm = settingsVm,
                        onBack = { navController.popBackStack() },
                        onOpenEqualizer = { navController.navigate("equalizer") },
                        onOpenSources = { navController.navigate("sources") },
                        onOpenDeveloper = { navController.navigate("developer") },
                        onOpenBackup = { navController.navigate("backup") },
                        onOpenStorage = { navController.navigate("storage") }
                    )
                }
                composable("equalizer") {
                    EqualizerScreen(onBack = { navController.popBackStack() })
                }
                composable("sources") {
                    SourcesScreen(onBack = { navController.popBackStack() })
                }
                composable("developer") {
                    DeveloperScreen(onBack = { navController.popBackStack() })
                }
                composable("backup") {
                    BackupScreen(onBack = { navController.popBackStack() })
                }
                composable("storage") {
                    StorageScreen(onBack = { navController.popBackStack() })
                }
                composable("playlist/{playlistId}") { entry ->
                    PlaylistScreen(
                        playlistId = entry.arguments?.getString("playlistId") ?: LIKED_PLAYLIST_ID,
                        lib = libraryVm,
                        player = playerVm,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("player") {
                    PlayerScreen(
                        player = playerVm,
                        lib = libraryVm,
                        layout = settingsState.playerLayout,
                        onBack = { navController.popBackStack() },
                        onOpenArtist = { id, name ->
                            navController.navigate("artist/${Uri.encode(id)}?name=${Uri.encode(name)}")
                        },
                        onOpenAlbum = { id, name ->
                            navController.navigate("album/${Uri.encode(id)}?name=${Uri.encode(name)}")
                        },
                        onOpenFullscreenLyrics = { navController.navigate("lyrics") }
                    )
                }
                composable("lyrics") {
                    FullscreenLyricsScreen(
                        player = playerVm,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = "artist/{artistId}?name={name}",
                    arguments = listOf(navArgument("name") { defaultValue = "" })
                ) { entry ->
                    ArtistScreen(
                        artistId = entry.arguments?.getString("artistId").orEmpty(),
                        artistName = entry.arguments?.getString("name").orEmpty(),
                        player = playerVm,
                        lib = libraryVm,
                        onBack = { navController.popBackStack() },
                        onOpenAlbum = { id, name ->
                            navController.navigate("album/${Uri.encode(id)}?name=${Uri.encode(name)}")
                        }
                    )
                }
                composable(
                    route = "album/{albumId}?name={name}",
                    arguments = listOf(navArgument("name") { defaultValue = "" })
                ) { entry ->
                    AlbumScreen(
                        albumId = entry.arguments?.getString("albumId").orEmpty(),
                        albumName = entry.arguments?.getString("name").orEmpty(),
                        player = playerVm,
                        lib = libraryVm,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("account") {
                    AccountScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}

@Composable
private fun FloatingNavBar(
    currentRoute: String?,
    onTab: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(30.dp),
            shadowElevation = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                NavTab(Icons.Rounded.Home, "Home", currentRoute == "home") { onTab("home") }
                NavTab(Icons.Rounded.Explore, "Explore", currentRoute == "explore") { onTab("explore") }
                NavTab(Icons.Rounded.Radio, "Radio", currentRoute == "radio") { onTab("radio") }
                NavTab(Icons.Rounded.LibraryMusic, "Library", currentRoute == "library") { onTab("library") }
                NavTab(Icons.Rounded.Search, "Search", currentRoute == "search") { onTab("search") }
            }
        }
    }
}

@Composable
private fun NavTab(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
