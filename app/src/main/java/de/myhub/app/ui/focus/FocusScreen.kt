package de.myhub.app.ui.focus

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import de.myhub.app.ui.common.ScreenHeader
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun FocusScreen(onBack: () -> Unit, vm: FocusViewModel = viewModel()) {
    val selected by vm.selectedMinutes.collectAsState()
    val remaining by vm.remainingSec.collectAsState()
    val running by vm.running.collectAsState()
    val history by vm.history.collectAsState()

    // Bildschirm anlassen, solange der Timer läuft
    val view = LocalView.current
    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }

    val total = selected * 60
    val today = LocalDate.now()
    val days = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val minutesPerDay = days.map { history[it.toString()] ?: 0 }
    val maxMinutes = (minutesPerDay.maxOrNull() ?: 0).coerceAtLeast(1)

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth()) { ScreenHeader("Fokus-Timer", onBack) }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            vm.options.forEach { m ->
                FilterChip(selected = selected == m, onClick = { vm.select(m) }, label = { Text("$m Min") }, enabled = !running)
            }
        }

        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { if (total > 0) remaining.toFloat() / total else 0f },
                modifier = Modifier.size(240.dp),
                strokeWidth = 12.dp,
            )
            Text(
                "%02d:%02d".format(remaining / 60, remaining % 60),
                style = MaterialTheme.typography.displayLarge,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (running) {
                Button(onClick = { vm.pause() }) { Text("Pause") }
            } else {
                Button(onClick = { vm.start() }, enabled = remaining > 0) { Text(if (remaining < total) "Weiter" else "Start") }
            }
            OutlinedButton(onClick = { vm.reset() }) { Text("Zurücksetzen") }
        }

        Text(
            "Heute fokussiert: ${minutesPerDay.last()} Minuten",
            style = MaterialTheme.typography.titleMedium,
        )

        Row(
            Modifier.fillMaxWidth().height(140.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom,
        ) {
            days.forEachIndexed { i, d ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${minutesPerDay[i]}", style = MaterialTheme.typography.labelSmall)
                    Box(
                        Modifier
                            .width(28.dp)
                            .height((80 * minutesPerDay[i] / maxMinutes).coerceAtLeast(4).dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp)),
                    )
                    Text(
                        d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.GERMAN),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }

        Text(
            "Der Timer läuft, solange MYHUB geöffnet ist. Beim Ablauf vibriert das Handy.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
