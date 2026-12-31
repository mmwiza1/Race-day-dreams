package org.racedaydreams.coach

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.racedaydreams.coach.strength.HistoricalLogDraft
import org.racedaydreams.coach.strength.SharedHistoricalStrengthForm
import org.racedaydreams.coach.strength.historicalStarts
import org.racedaydreams.domain.strength.StrengthSession

/** Android's date picker, exercise picker and system Back around the shared past-workout form. */
@Composable
internal fun StrengthForm(
    s: CoachUiState,
    model: CoachViewModel,
    plannedDate: LocalDate?,
    editing: StrengthSession? = null,
    onLeave: (() -> Unit)? = null,
    onDraftChanged: (Boolean) -> Unit = {},
    done: () -> Unit,
) {
    val today = LocalDate.now()
    val store = LocalTypedDrafts.current
    val draft =
        remember(store, editing?.id(), plannedDate) {
            store?.let { HistoricalLogDraft(it, editing?.id(), plannedDate?.toString()) }
        }
    val saved = {
        draft?.clear()
        done()
    }
    SharedHistoricalStrengthForm(
        state = s,
        editing = editing,
        day = plannedDate?.coerceAtMost(today) ?: today,
        newId = { UUID.randomUUID().toString() },
        now = Instant::now,
        exercisePicker = { selected, label, chip, choose ->
            ExercisePicker(
                s,
                selected,
                choose,
                label,
                showExclusionNotice = true,
                modifier = if (chip) Modifier else Modifier.fillMaxWidth(),
                chip = chip,
            )
        },
        setUnit = { model.settings.setting("mass.unit", it.name) },
        save = { model.strength.saveStrength(it, saved, plannedDate) },
        savePlates = model.settings::plates,
        draft = draft,
        onChanged = onDraftChanged,
        onLeave = onLeave,
        source =
            s.imports[editing?.id()]?.let {
                org.racedaydreams.coach.health.ImportedText.summary(it, ::friendlyDate)
            },
        starts =
            remember(s.gymProgramme, s.savedWorkouts, s.strengthSessions, editing?.id()) {
                s.historicalStarts(
                    editing?.let { it.startedAt().atOffset(it.offset()).toLocalDate() }
                        ?: plannedDate
                        ?: today,
                    editing?.id(),
                )
            },
        dateLabel = ::friendlyDate,
        backHandler = { enabled, ask -> BackHandler(enabled, ask) },
    )
}
