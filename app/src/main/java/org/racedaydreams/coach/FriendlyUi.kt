package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.semantics.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

fun friendlyDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.UK))

fun shortDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("d MMM uuuu", Locale.UK))

fun workoutName(category: org.racedaydreams.domain.WorkoutCategory) =
    org.racedaydreams.domain.presentation.CalendarData.label(category)
