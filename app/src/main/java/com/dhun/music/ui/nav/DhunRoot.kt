package com.dhun.music.ui.nav

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
import com.dhun.music.ui.theme.TextSecondary
import com.dhun.music.ui.theme.Violet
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
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val showTabs = route == "home" || route == "search" || route == "library"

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
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        TabItem(
                            icon = Icons.Rounded.Home,
                            label = "Home",
                            selected = route == "home",
                            onClick = { navController.switchTab("home") }
                        )
                        TabItem(
                            icon = Icons.Rounded.Search,
                            label = "Search",
                            selected = route == "search",
                            onClick = { navController.switchTab("search") }
                        )
                        TabItem(
                            icon = Icons.Rounded.LibraryMusic,
                            label = "Library",
                            selected = route == "library",
                            onClick = { navController.switchTab("library") }
                        )
                    }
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
                    onOpenSettings = { navController.navigate("settings") }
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
}

@Composable
private fun RowScope.TabItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(imageVector = icon, contentDescription = label) },
        label = { Text(label) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = Violet,
            selectedTextColor = Violet,
            indicatorColor = Violet.copy(alpha = 0.15f),
            unselectedIconColor = TextSecondary,
            unselectedTextColor = TextSecondary
        )
    )
}

private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
