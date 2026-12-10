package org.racedaydreams.coach.strength

import androidx.compose.runtime.Composable
import org.racedaydreams.coach.decimal
import org.racedaydreams.coach.friendlyDate
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.strength.StrengthSession

/** Android entry point; the screen itself is shared with iOS (0.24 Part 7D). */
@Composable
fun StrengthRecordsScreen(
    sessions: List<StrengthSession>,
    unit: MassUnit,
    historicalCount: Int,
    onHistory: () -> Unit,
    onWorkout: (String) -> Unit,
    onBack: () -> Unit,
) =
    SharedStrengthRecordsScreen(
        sessions,
        unit,
        historicalCount,
        onHistory,
        onWorkout,
        onBack,
        now = { java.time.Instant.now() },
        friendlyDate = ::friendlyDate,
        decimal = ::decimal,
    )
