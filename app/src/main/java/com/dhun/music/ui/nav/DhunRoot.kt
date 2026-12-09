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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.dhun.music.ui.screens.DownloadsScreen
import com.dhun.music.ui.screens.HomeScreen
import com.dhun.music.ui.screens.LIKED_PLAYLIST_ID
import com.dhun.music.ui.screens.LibraryScreen
import com.dhun.music.ui.screens.PlaylistScreen
import com.dhun.music.ui.screens.PlayerScreen
import com.dhun.music.ui.screens.SearchScreen
import com.dhun.music.ui.screens.SettingsScreen
import com.dhun.music.ui.theme.NovaTheme
import com.dhun.music.vm.HomeViewModel
import com.dhun.music.vm.LibraryViewModel
import com.dhun.music.vm.PlayerViewModel
import com.dhun.music.vm.SearchViewModel
import com.dhun.music.vm.SettingsViewModel

@Composable
fun DhunRoot() {
    val context = LocalContext.current
    val navController = rememberNavController()

    val homeVm = rememberVm<HomeViewModel> { HomeViewModel(it.graph.music) }
    val searchVm = rememberVm<SearchViewModel> { SearchViewModel(it.graph.music, it.graph.settings) }
    val libraryVm = rememberVm<LibraryViewModel> { LibraryViewModel(it.graph.library) }
    val playerVm = rememberVm<PlayerViewModel> {
        PlayerViewModel(it.graph.player, it.graph.music, it.graph.downloads)
    }
    val settingsVm = rememberVm<SettingsViewModel> { SettingsViewModel(it.graph.settings, it.graph.music) }

    val playerState by playerVm.state.collectAsStateWithLifecycle()
    val libraryState by libraryVm.state.collectAsStateWithLifecycle()
    val settingsState by settingsVm.state.collectAsStateWithLifecycle()

    val darkTheme = when (settingsState.themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val showTabs = route == "home" || route == "search" || route == "library"
    var showQuickActions by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    NovaTheme(darkTheme = darkTheme) {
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
                            onTab = { navController.switchTab(it) },
                            onQuickAction = { showQuickActions = true }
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
                        onOpenSettings = { navController.navigate("settings") },
                        onOpenSearch = { navController.switchTab("search") }
                    )
                }
                composable("search") {
                    SearchScreen(vm = searchVm, player = playerVm, lib = libraryVm)
                }
                composable("library") {
                    LibraryScreen(
                        lib = libraryVm,
                        onOpenLiked = { navController.navigate("playlist/$LIKED_PLAYLIST_ID") },
                        onOpenPlaylist = { id -> navController.navigate("playlist/$id") },
                        onOpenDownloads = { navController.navigate("downloads") },
                        onOpenAccount = { navController.navigate("account") }
                    )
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
                        onBack = { navController.popBackStack() },
                        onOpenArtist = { id, name ->
                            navController.navigate("artist/${Uri.encode(id)}?name=${Uri.encode(name)}")
                        },
                        onOpenAlbum = { id, name ->
                            navController.navigate("album/${Uri.encode(id)}?name=${Uri.encode(name)}")
                        }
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
                composable("downloads") {
                    DownloadsScreen(
                        player = playerVm,
                        lib = libraryVm,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("account") {
                    AccountScreen(onBack = { navController.popBackStack() })
                }
                composable("settings") {
                    SettingsScreen(vm = settingsVm, onBack = { navController.popBackStack() })
                }
            }
        }

        if (showQuickActions) {
            ModalBottomSheet(
                onDismissRequest = { showQuickActions = false },
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text(
                        text = "Quick actions",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(12.dp))
                    QuickActionRow(
                        icon = Icons.Rounded.Shuffle,
                        title = "Shuffle liked songs",
                        subtitle = "${libraryState.liked.size} tracks"
                    ) {
                        if (libraryState.liked.isNotEmpty()) {
                            playerVm.setShuffle(true)
                            playerVm.playList(libraryState.liked, 0)
                        }
                        showQuickActions = false
                    }
                    QuickActionRow(
                        icon = Icons.Rounded.Search,
                        title = "Search music",
                        subtitle = "Jamendo catalog"
                    ) {
                        showQuickActions = false
                        navController.switchTab("search")
                    }
                    QuickActionRow(
                        icon = Icons.Rounded.PlaylistAdd,
                        title = "Your library",
                        subtitle = "Playlists, downloads, account"
                    ) {
                        showQuickActions = false
                        navController.switchTab("library")
                    }
                    QuickActionRow(
                        icon = Icons.Rounded.Settings,
                        title = "Settings",
                        subtitle = "Theme, Jamendo client id"
                    ) {
                        showQuickActions = false
                        navController.navigate("settings")
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun QuickActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = CircleShape,
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FloatingNavBar(
    currentRoute: String?,
    onTab: (String) -> Unit,
    onQuickAction: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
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
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                NavTab(
                    icon = Icons.Rounded.Home,
                    label = "Home",
                    selected = currentRoute == "home",
                    onClick = { onTab("home") }
                )
                NavTab(
                    icon = Icons.Rounded.Search,
                    label = "Search",
                    selected = currentRoute == "search",
                    onClick = { onTab("search") }
                )
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onQuickAction),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Quick actions",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
                NavTab(
                    icon = Icons.Rounded.LibraryMusic,
                    label = "Library",
                    selected = currentRoute == "library",
                    onClick = { onTab("library") }
                )
                NavTab(
                    icon = Icons.Rounded.Person,
                    label = "Account",
                    selected = false,
                    onClick = { onTab("account") }
                )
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
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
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
