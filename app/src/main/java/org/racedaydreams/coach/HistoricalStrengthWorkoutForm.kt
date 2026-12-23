package org.racedaydreams.coach

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.racedaydreams.coach.strength.SharedHistoricalStrengthForm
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
    SharedHistoricalStrengthForm(
        state = s,
        editing = editing,
        day = plannedDate?.coerceAtMost(today) ?: today,
        newId = { UUID.randomUUID().toString() },
        now = Instant::now,
        dateField = { value, change ->
            DateInput("Session date", value, change, latest = today, compact = true)
        },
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
        save = { model.strength.saveStrength(it, done, plannedDate) },
        savePlates = model.settings::plates,
        onChanged = onDraftChanged,
        onLeave = onLeave,
        backHandler = { enabled, ask -> BackHandler(enabled, ask) },
    )
}
