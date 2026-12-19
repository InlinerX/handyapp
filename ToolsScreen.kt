package de.myhub.app.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

private data class Tool(val name: String, val icon: ImageVector, val route: String? = null)

private val tools = listOf(
    Tool("Videos", Icons.Rounded.PlayCircle, "tool/video"),
    Tool("Fokus-Timer", Icons.Rounded.Timer, "tool/focus"),
    Tool("Wetter", Icons.Rounded.WbSunny, "tool/weather"),
    Tool("Notizen", Icons.Rounded.StickyNote2, "tool/notes"),
    Tool("QR-Codes", Icons.Rounded.QrCode2),
    Tool("Dateien", Icons.Rounded.Folder),
    Tool("Passwort-Safe", Icons.Rounded.Lock),
    Tool("Clipboard", Icons.Rounded.ContentPaste),
    Tool("Kalender", Icons.Rounded.CalendarMonth),
)

@Composable
fun ToolsScreen(onOpen: (String) -> Unit, onComingSoon: (String) -> Unit) {
    Column(Modifier.padding(16.dp)) {
        Text("Tools", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 16.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(tools) { tool ->
                Card(
                    onClick = { if (tool.route != null) onOpen(tool.route) else onComingSoon(tool.name) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(tool.icon, tool.name, tint = MaterialTheme.colorScheme.primary)
                        Text(tool.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
        }
    }
}
