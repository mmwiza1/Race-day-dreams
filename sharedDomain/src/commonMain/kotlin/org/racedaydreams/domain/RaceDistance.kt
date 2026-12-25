package org.racedaydreams.domain

enum class RaceDistance(private val km: Double, private val displayLabel: String) {
    FIVE_K(5.0, "5K"),
    TEN_K(10.0, "10K"),
    HALF_MARATHON(21.0975, "Half Marathon"),
    MARATHON(42.195, "Marathon"),
    GENERAL_FITNESS(0.0, "General Fitness / Zone 2"),
    /**
     * 0.35: a HYROX race. Its eight runs total 8 km, which is real running in a week's distance,
     * but its finishing time includes eight stations: never a pace, prediction or running best.
     */
    HYROX(8.0, "HYROX");

    fun label(): String = displayLabel

    fun kilometres(): Double = km

    /** A race whose finishing time is a running time. */
    fun isRunningRace(): Boolean = this != GENERAL_FITNESS && this != HYROX

    companion object {
        /** What can be chosen where only running is planned. */
        @kotlin.jvm.JvmStatic fun running(): List<RaceDistance> = entries.filter { it != HYROX }
    }
}
