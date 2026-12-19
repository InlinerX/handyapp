package de.myhub.app.ui.weather

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import de.myhub.app.ui.common.ScreenHeader
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WeatherScreen(onBack: () -> Unit, vm: WeatherViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val results by vm.results.collectAsState()
    var query by remember { mutableStateOf("") }

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Wetter", onBack)

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Stadt suchen") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { vm.search(query) }),
            trailingIcon = { IconButton(onClick = { vm.search(query) }) { Icon(Icons.Rounded.Search, "Suchen") } },
        )

        results.forEach { city ->
            Card(
                Modifier.fillMaxWidth().clickable { vm.select(city); query = "" },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Text("${city.name}, ${city.region}", Modifier.padding(16.dp))
            }
        }

        when (val s = state) {
            WeatherState.Idle -> Text(
                "Suche eine Stadt, um das Wetter zu sehen. Dafür wird Internet benötigt.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            WeatherState.Loading -> CircularProgressIndicator()
            is WeatherState.Error -> Text(s.message, color = MaterialTheme.colorScheme.error)
            is WeatherState.Ok -> {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = MaterialTheme.shapes.extraLarge,
                ) {
                    Column(Modifier.padding(24.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(s.city.name, style = MaterialTheme.typography.titleLarge)
                            IconButton(onClick = { vm.refresh() }) { Icon(Icons.Rounded.Refresh, "Aktualisieren") }
                        }
                        Text("${s.data.temp.roundToInt()}°C", style = MaterialTheme.typography.displayLarge)
                        Text(weatherText(s.data.code), style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Wind ${s.data.wind.roundToInt()} km/h · Luftfeuchte ${s.data.humidity} %",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
                Text("Nächste Tage", style = MaterialTheme.typography.titleMedium)
                s.data.days.forEach { d ->
                    val day = runCatching {
                        LocalDate.parse(d.date).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.GERMAN)
                    }.getOrDefault(d.date)
                    Card(
                        Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(day, Modifier.weight(0.2f))
                            Text(weatherText(d.code), Modifier.weight(0.5f))
                            Text("${d.min.roundToInt()}° / ${d.max.roundToInt()}°", Modifier.weight(0.3f))
                        }
                    }
                }
                Text(
                    "Daten: Open-Meteo.com",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
