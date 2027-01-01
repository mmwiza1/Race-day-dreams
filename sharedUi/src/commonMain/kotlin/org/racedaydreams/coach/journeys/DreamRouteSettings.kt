package org.racedaydreams.coach.journeys

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.racedaydreams.coach.*
import org.racedaydreams.coach.application.applicationIoDispatcher
import org.racedaydreams.domain.support.DreamRoutes
import org.racedaydreams.storage.SqliteRunningSupportArchives
import org.racedaydreams.storage.SqliteRunningSupportArchives.DreamPreferences

/** One run shown on a course: which courses, and where it begins. The same on both phones. */
@Composable
fun DreamRouteSettings(support: SqliteRunningSupportArchives) {
    val scope = rememberCoroutineScope()
    var current by remember(support) { mutableStateOf<DreamPreferences?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(support, attempt) {
        error = null
        try {
            current = withContext(applicationIoDispatcher()) { support.dreamPreferences() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            error = "Could not load Dream Route settings."
        }
    }
    fun save(next: DreamPreferences) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                withContext(applicationIoDispatcher()) { support.saveDreamPreferences(next) }
                current = next
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error = "Could not save Dream Route settings. Try again."
            } finally {
                busy = false
            }
        }
    }
    Panel {
        Text(
            "Dream Routes",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            "Shows one run on a marathon course, separate from your real route. A run that counts for a virtual journey is shown there instead."
        )
        val saved = current
        if (saved != null) {
            CheckRow("Show new runs on a Dream Route", saved.enabled, !busy) {
                save(saved.copy(enabled = it))
            }
            if (saved.enabled) {
                DreamRoutes.routes().forEach { city ->
                    val id = city.id()
                    CheckRow(city.name(), id in saved.cities, !busy) {
                        val cities = if (it) saved.cities + id else saved.cities - id
                        save(saved.copy(cities = cities))
                    }
                }
                if (saved.cities.isEmpty()) Text("Choose a course, or new runs get no Dream Route.")
                Text("Where a run begins", style = MaterialTheme.typography.titleMedium)
                Column(Modifier.selectableGroup()) {
                    DreamRoutes.Begin.entries.forEach { begin ->
                        Row(
                            Modifier.fillMaxWidth()
                                .heightIn(min = CoachSpace.Touch)
                                .selectable(
                                    saved.begin == begin,
                                    enabled = !busy,
                                    role = Role.RadioButton,
                                    onClick = { save(saved.copy(begin = begin)) },
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related),
                        ) {
                            RadioButton(saved.begin == begin, onClick = null, enabled = !busy)
                            Text(begin.label, Modifier.weight(1f))
                        }
                    }
                }
                QuietNote("Runs that already have a Dream Route keep it.")
            }
        } else if (error != null) {
            TextButton(onClick = { attempt++ }) { Text("Try again") }
        } else CoachBusy("Loading Dream Route settings")
        error?.let { FormMessage(it) }
    }
}
