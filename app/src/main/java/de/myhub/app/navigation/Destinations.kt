package de.myhub.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.graphics.vector.ImageVector

enum class Dest(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Home", Icons.Rounded.Home),
    Links("links", "Links", Icons.Rounded.Link),
    Music("music", "Musik", Icons.Rounded.MusicNote),
    Tools("tools", "Tools", Icons.Rounded.Apps),
    Profile("profile", "Profil", Icons.Rounded.Person),
}
