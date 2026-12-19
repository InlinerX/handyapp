package de.myhub.app.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import de.myhub.app.settings.SettingsViewModel
import de.myhub.app.ui.home.HomeScreen
import de.myhub.app.ui.links.LinksScreen
import de.myhub.app.ui.links.LinksViewModel
import de.myhub.app.ui.music.MusicScreen
import de.myhub.app.ui.music.MusicViewModel
import de.myhub.app.ui.profile.ProfileScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import de.myhub.app.ui.focus.FocusScreen
import de.myhub.app.ui.notes.NotesScreen
import de.myhub.app.ui.notes.NotesViewModel
import de.myhub.app.ui.tools.ToolsScreen
import de.myhub.app.ui.video.VideoScreen
import de.myhub.app.ui.weather.WeatherScreen
import kotlinx.coroutines.launch

@Composable
fun AppRoot(
    settingsVm: SettingsViewModel,
    linksVm: LinksViewModel,
    sharedUrl: String?,
    onSharedConsumed: () -> Unit,
) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val settings by settingsVm.settings.collectAsState()
    val notesVm: NotesViewModel = viewModel()
    val musicVm: MusicViewModel = viewModel()

    fun go(dest: Dest) {
        nav.navigate(dest.route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun comingSoon(feature: String) {
        scope.launch { snackbar.showSnackbar("$feature kommt in einem der nächsten Module.") }
    }

    LaunchedEffect(sharedUrl) {
        if (sharedUrl != null) go(Dest.Links)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar {
                Dest.entries.forEach { dest ->
                    NavigationBarItem(
                        selected = currentRoute == dest.route ||
                            (dest == Dest.Tools && currentRoute?.startsWith("tool/") == true),
                        onClick = { go(dest) },
                        icon = { Icon(dest.icon, dest.label) },
                        label = { Text(dest.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Dest.Home.route,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(tween(250)) },
            exitTransition = { fadeOut(tween(150)) },
            popEnterTransition = { fadeIn(tween(250)) },
            popExitTransition = { fadeOut(tween(150)) },
        ) {
            composable(Dest.Home.route) {
                HomeScreen(
                    userName = settings.userName,
                    linksVm = linksVm,
                    notesVm = notesVm,
                    musicVm = musicVm,
                    onOpenRoute = { nav.navigate(it) },
                    onNavigate = { go(it) },
                    onComingSoon = { comingSoon(it) },
                )
            }
            composable(Dest.Links.route) {
                LinksScreen(vm = linksVm, sharedUrl = sharedUrl, onSharedConsumed = onSharedConsumed)
            }
            composable(Dest.Music.route) { MusicScreen(musicVm) }
            composable(Dest.Tools.route) {
                ToolsScreen(onOpen = { nav.navigate(it) }, onComingSoon = { comingSoon(it) })
            }
            composable("tool/notes") { NotesScreen(vm = notesVm, onBack = { nav.popBackStack() }) }
            composable("tool/weather") { WeatherScreen(onBack = { nav.popBackStack() }) }
            composable("tool/focus") { FocusScreen(onBack = { nav.popBackStack() }) }
            composable("tool/video") { VideoScreen(onBack = { nav.popBackStack() }, linksVm = linksVm) }
            composable(Dest.Profile.route) { ProfileScreen(settingsVm) }
        }
    }
}
