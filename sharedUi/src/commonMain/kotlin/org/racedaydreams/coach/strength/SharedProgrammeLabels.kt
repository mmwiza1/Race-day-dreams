package org.racedaydreams.coach.strength

fun programmeLabel(value: String) =
    when (value) {
        "SUPPORT_RUNNING" -> "Support my running"
        "STRENGTH" -> "Get stronger"
        "MUSCLE" -> "Build muscle"
        "POWER" -> "Power / athletic performance"
        "GENERAL" -> "General strength & fitness"
        "ENDURANCE" -> "Muscular endurance"
        "MOBILITY" -> "Move more freely"
        "BALANCE" -> "Balance and stability"
        "MAINTAIN" -> "Keep my fitness"
        "SUPPORT_CLIMBING" -> "Support my climbing"
        "SUPPORT_HYROX" -> "Support HYROX"
        "PULL_UP_BAR" -> "Overhead pull-up bar"
        "SECURE_LOW_BAR" -> "Low bar for rows"
        "PARALLEL_BARS" -> "Parallel bars for dips"
        "RESISTANCE_BAND" -> "Resistance band (any kind)"
        "LONG_BAND" -> "Long loop band"
        "MINI_BAND" -> "Short loop band"
        "TUBE_BAND" -> "Band with handles"
        "SECURE_BAND_ANCHOR" -> "Somewhere firm to fix a band"
        else -> value.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
    }
