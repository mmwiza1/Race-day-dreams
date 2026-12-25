package org.racedaydreams.domain.hyrox

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.time.*

/** 0.35: the eight stations in race order. [exerciseId] is the existing catalogue exercise. */
enum class HyroxStation(val label: String, val exerciseId: String) {
    SKI("SkiErg", "ski-erg"),
    SLED_PUSH("Sled push", "sled-push"),
    SLED_PULL("Sled pull", "sled-rope-pull"),
    BURPEE_BROAD_JUMP("Burpee broad jump", "burpee-broad-jump"),
    ROW("Row", "rowing-machine"),
    FARMERS_CARRY("Farmer's carry", "farmers-carry"),
    SANDBAG_LUNGE("Sandbag lunge", "sandbag-walking-lunge"),
    WALL_BALL("Wall balls", "wall-ball");

    /** One based, as printed on the race floor. */
    val number: Int
        get() = ordinal + 1

    companion object {
        @JvmStatic
        fun of(exerciseId: String?): HyroxStation? =
            entries.firstOrNull { it.exerciseId == exerciseId }
    }
}

/** How many people share the race. Relay and adaptive races are deliberately absent. */
enum class HyroxFormat(val label: String) {
    SINGLES("Singles"),
    DOUBLES("Doubles"),
}

/** The divisions this app can describe correctly. Stored by name; never rename or reuse one. */
enum class HyroxDivision(val label: String, val format: HyroxFormat, val pro: Boolean) {
    WOMEN("Women", HyroxFormat.SINGLES, false),
    WOMEN_PRO("Women Pro", HyroxFormat.SINGLES, true),
    MEN("Men", HyroxFormat.SINGLES, false),
    MEN_PRO("Men Pro", HyroxFormat.SINGLES, true),
    DOUBLES_WOMEN("Doubles Women", HyroxFormat.DOUBLES, false),
    DOUBLES_WOMEN_PRO("Doubles Women Pro", HyroxFormat.DOUBLES, true),
    DOUBLES_MEN("Doubles Men", HyroxFormat.DOUBLES, false),
    DOUBLES_MEN_PRO("Doubles Men Pro", HyroxFormat.DOUBLES, true),
    DOUBLES_MIXED("Doubles Mixed", HyroxFormat.DOUBLES, false),
}

/** What the rulebook prescribes at one station. A race figure, never a training starting point. */
data class HyroxPrescription(
    val station: HyroxStation,
    val metres: Int? = null,
    val repetitions: Int? = null,
    /**
     * Kilograms: the sled with its plates, the sandbag or ball, or one kettlebell. See [loadLabel].
     */
    val loadKg: Double? = null,
    /** Wall ball target. Null for mixed doubles, where each athlete throws to their own target. */
    val targetMetres: Double? = null,
) {
    init {
        require((metres == null) != (repetitions == null)) { "A station has one amount of work." }
    }

    val loadLabel: String?
        get() =
            loadKg?.let {
                val kg = if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
                when (station) {
                    HyroxStation.SLED_PUSH,
                    HyroxStation.SLED_PULL -> "$kg kg including the sled"
                    HyroxStation.FARMERS_CARRY -> "2 × $kg kg"
                    else -> "$kg kg"
                }
            }
}

/** One season's published rules. A new season is added beside the old ones, never over them. */
data class HyroxStandard(
    /** Stored with every race and result, so a later rulebook never changes them. */
    val id: String,
    val season: String,
    val sources: List<String>,
    /** When the files were produced; the rulebooks print no publication date. */
    val filesDated: LocalDate,
    val verifiedOn: LocalDate,
    val runs: Int,
    val runMetres: Int,
    private val loads: Map<HyroxStation, Triple<Double, Double, Double>>,
) {
    val totalRunMetres: Int
        get() = runs * runMetres

    fun prescription(station: HyroxStation, division: HyroxDivision): HyroxPrescription {
        val load = loads[station]
        val kg =
            when (division) {
                HyroxDivision.WOMEN,
                HyroxDivision.DOUBLES_WOMEN -> load?.first
                HyroxDivision.MEN_PRO,
                HyroxDivision.DOUBLES_MEN_PRO -> load?.third
                else -> load?.second
            }
        return when (station) {
            HyroxStation.SKI,
            HyroxStation.ROW -> HyroxPrescription(station, metres = 1000)
            HyroxStation.SLED_PUSH,
            HyroxStation.SLED_PULL -> HyroxPrescription(station, metres = 50, loadKg = kg)
            HyroxStation.BURPEE_BROAD_JUMP -> HyroxPrescription(station, metres = 80)
            HyroxStation.FARMERS_CARRY -> HyroxPrescription(station, metres = 200, loadKg = kg)
            HyroxStation.SANDBAG_LUNGE -> HyroxPrescription(station, metres = 100, loadKg = kg)
            HyroxStation.WALL_BALL ->
                HyroxPrescription(
                    station,
                    repetitions = 100,
                    loadKg = kg,
                    targetMetres =
                        when (division) {
                            HyroxDivision.DOUBLES_MIXED -> null
                            HyroxDivision.WOMEN,
                            HyroxDivision.WOMEN_PRO,
                            HyroxDivision.DOUBLES_WOMEN,
                            HyroxDivision.DOUBLES_WOMEN_PRO -> 2.7
                            else -> 3.0
                        },
                )
        }
    }

    fun prescriptions(division: HyroxDivision): List<HyroxPrescription> =
        HyroxStation.entries.map { prescription(it, division) }
}

/**
 * 0.35: the maintained competition standards. Evidence, dates and unsupported formats are in
 * docs/hyrox-0.35/19A-RESEARCH-AND-POLICY.md. Race Day Dreams is not connected with HYROX.
 */
object HyroxStandards {
    val SEASON_2026_27 =
        HyroxStandard(
            id = "2026-27",
            season = "2026/27",
            sources =
                listOf(
                    "https://maintain.hyrox.com/rulebooks/HYROX_RulebookSingles_EN.pdf",
                    "https://maintain.hyrox.com/rulebooks/HYROX_RulebookDoubles_EN.pdf",
                ),
            filesDated = CalendarDates.of(2026, 9, 14),
            verifiedOn = CalendarDates.of(2026, 12, 25),
            runs = 8,
            runMetres = 1000,
            // Women; men, women's pro and mixed doubles; men's pro.
            loads =
                mapOf(
                    HyroxStation.SLED_PUSH to Triple(102.0, 152.0, 202.0),
                    HyroxStation.SLED_PULL to Triple(78.0, 103.0, 153.0),
                    HyroxStation.FARMERS_CARRY to Triple(16.0, 24.0, 32.0),
                    HyroxStation.SANDBAG_LUNGE to Triple(10.0, 20.0, 30.0),
                    HyroxStation.WALL_BALL to Triple(4.0, 6.0, 9.0),
                ),
        )

    val all: List<HyroxStandard> = listOf(SEASON_2026_27)

    /** Used for a new race only. A saved race keeps the standard it was made with. */
    val latest: HyroxStandard
        get() = all.last()

    @JvmStatic fun find(id: String?): HyroxStandard? = all.firstOrNull { it.id == id }
}
