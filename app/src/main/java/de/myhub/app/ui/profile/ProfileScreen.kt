package de.myhub.app.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import de.myhub.app.settings.SettingsViewModel
import de.myhub.app.ui.theme.AccentOptions
import de.myhub.app.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(vm: SettingsViewModel) {
    val settings by vm.settings.collectAsState()
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }
    var name by remember { mutableStateOf(settings.userName) }
    LaunchedEffect(settings.userName) { name = settings.userName }
    var confirmReset by remember { mutableStateOf(false) }

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Profil", style = MaterialTheme.typography.headlineMedium)

        Text("Name", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text("Wie soll ich dich nennen?") },
                singleLine = true, modifier = Modifier.weight(1f),
            )
            Button(onClick = { vm.setUserName(name) }, modifier = Modifier.padding(top = 8.dp)) { Text("OK") }
        }

        Text("Design", style = MaterialTheme.typography.titleMedium)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = settings.themeMode == mode,
                    onClick = { vm.setThemeMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                ) { Text(mode.label) }
            }
        }

        Text("Akzentfarbe", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AccentOptions.forEachIndexed { index, option ->
                val selected = settings.accentIndex == index
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(option.color)
                        .border(
                            BorderStroke(if (selected) 3.dp else 0.dp, MaterialTheme.colorScheme.onBackground),
                            CircleShape,
                        )
                        .clickable { vm.setAccent(index) },
                )
            }
        }

        Text("Über MYHUB", style = MaterialTheme.typography.titleMedium)
        Text("MYHUB · Version $version", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "Alle Daten bleiben lokal auf deinem Gerät. Export/Import und Datensicherung folgen in einem späteren Modul.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Einstellungen zurücksetzen")
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Einstellungen zurücksetzen?") },
            text = { Text("Design, Akzentfarbe und Name werden zurückgesetzt. Deine gespeicherten Links bleiben erhalten.") },
            confirmButton = { TextButton(onClick = { vm.resetSettings(); confirmReset = false }) { Text("Zurücksetzen") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Abbrechen") } },
        )
    }
}
