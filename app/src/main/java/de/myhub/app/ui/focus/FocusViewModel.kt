package de.myhub.app.ui.focus

import android.app.Application
import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.ceil

private val Context.focusStore: DataStore<Preferences> by preferencesDataStore(name = "myhub_focus")

class FocusViewModel(private val app: Application) : AndroidViewModel(app) {
    val options = listOf(15, 25, 45)
    val selectedMinutes = MutableStateFlow(25)
    val remainingSec = MutableStateFlow(25 * 60)
    val running = MutableStateFlow(false)
    private var job: Job? = null

    /** Datum (yyyy-MM-dd) -> Fokus-Minuten */
    val history: StateFlow<Map<String, Int>> = app.focusStore.data.map { prefs ->
        prefs.asMap().entries
            .filter { it.key.name.startsWith("focus_") }
            .associate { it.key.name.removePrefix("focus_") to ((it.value as? Int) ?: 0) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    fun select(minutes: Int) {
        if (running.value) return
        selectedMinutes.value = minutes
        remainingSec.value = minutes * 60
    }

    fun start() {
        if (running.value) return
        running.value = true
        val endAt = System.currentTimeMillis() + remainingSec.value * 1000L
        job = viewModelScope.launch {
            while (true) {
                val left = ceil((endAt - System.currentTimeMillis()) / 1000.0).toInt()
                if (left <= 0) break
                remainingSec.value = left
                delay(250)
            }
            remainingSec.value = 0
            running.value = false
            record(selectedMinutes.value)
            vibrate()
        }
    }

    fun pause() {
        job?.cancel()
        running.value = false
    }

    fun reset() {
        job?.cancel()
        running.value = false
        remainingSec.value = selectedMinutes.value * 60
    }

    private suspend fun record(minutes: Int) {
        val key = intPreferencesKey("focus_${LocalDate.now()}")
        app.focusStore.edit { it[key] = (it[key] ?: 0) + minutes }
    }

    private fun vibrate() {
        val v = app.getSystemService(Vibrator::class.java)
        v?.vibrate(VibrationEffect.createOneShot(800, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}
