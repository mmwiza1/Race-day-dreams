package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import org.racedaydreams.coach.*
import org.racedaydreams.domain.strength.ProgrammeOverview

/** 0.36: the programme in one panel, before the athlete reads any single workout. */
@Composable
internal fun ProgrammeOverviewPanel(overview: ProgrammeOverview) =
    Box(Modifier.testTag("programme-overview")) {
        Panel {
            Text(
                "At a glance",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            StatRow(
                listOf(
                    Stat("Weeks", "${overview.weeks}"),
                    Stat("Workouts a week", "${overview.sessionsPerWeek}"),
                )
            )
            Line(
                "A usual week",
                overview.week.joinToString("\n") { "${it.title} · ${it.minutes} min" },
            )
            Line("Time", overview.length())
            if (overview.mainExercises.isNotEmpty())
                Line("Main exercises", overview.mainExercises.joinToString())
            Line(
                "How it builds",
                overview.phases
                    .joinToString(", then ") { (name, weeks) ->
                        "${name.lowercase()} ($weeks ${if (weeks == 1) "week" else "weeks"})"
                    }
                    .replaceFirstChar { it.uppercase() },
            )
            if (overview.goals.isNotEmpty())
                Line("Your goals", "Trains ${overview.goals.joinToString()}")
            Line(
                "Equipment you need",
                if (overview.equipment.isEmpty()) "None; every exercise uses your bodyweight"
                else overview.equipment.joinToString().replaceFirstChar { it.uppercase() },
            )
        }
    }

@Composable
private fun Line(label: String, value: String) =
    Column(Modifier.padding(top = CoachSpace.Related)) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
