package org.racedaydreams.coach.hyrox

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.racedaydreams.coach.*
import org.racedaydreams.domain.PaceCalculator
import org.racedaydreams.domain.race.SeasonRace
import org.racedaydreams.domain.time.LocalDate

/** Before and after a HYROX race. Nothing here is meant for use during it. */
@Composable
internal fun ColumnScope.HyroxRaceDay(
    state: CoachUiState,
    race: SeasonRace,
    today: LocalDate,
    dateLabel: (LocalDate) -> String,
    allRaces: (() -> Unit)?,
) {
    val details = race.hyrox ?: return
    HeroSurface(Discipline.STRENGTH, Glyph.FLAG, "Race day", Modifier) {
        HeroTitle(race.title)
        Text(raceCountdown(race.date.toEpochDay() - today.toEpochDay()))
        Text(dateLabel(race.date))
        StatRow(
            listOf(
                Stat(
                    "Your goal",
                    race.goal.targetTime()?.let { PaceCalculator.formatTime(it) }
                        ?: race.goal.mode().label(),
                ),
                Stat("Category", details.division.label),
            )
        )
    }
    ExpressiveSection("Your race", Glyph.FLAG, ChartHue.VIOLET) { HyroxStandardsTable(details) }
    allRaces?.let { open ->
        ActionGroup(null) { ActionRow("Your races", "Add, edit or reprioritise", onClick = open) }
    }
}
