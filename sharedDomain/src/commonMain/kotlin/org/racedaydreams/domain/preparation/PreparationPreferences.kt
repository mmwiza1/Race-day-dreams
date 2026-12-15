package org.racedaydreams.domain.preparation

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.settings.SettingsRepository

/**
 * The global preparation preference (owner decision D-2). Stored as one string in the existing
 * settings table, which backups already copy key by key and older versions restore without reading.
 * An absent or unrecognised value means [SHOW_STANDARD].
 */
enum class PreparationPreference {
    /** Show preparation, collapsed, with Standard selected (default, D-1). */
    SHOW_STANDARD,

    /** Show preparation, collapsed, with Quick selected. */
    QUICK_BY_DEFAULT,

    /**
     * Do not show suggestions. This never removes a structured running warm-up segment and never
     * stops anyone logging a warm-up set; a single workout can still show preparation (override).
     */
    HIDE,
}

/** What a workout screen should show, after the global preference and any per-workout choice. */
data class PreparationChoice(
    val level: PreparationLevel,
    /** False when suggestions are hidden and the user has not opened them for this workout. */
    val visible: Boolean,
    /** Preparation is always presented collapsed; starting the workout stays the primary action. */
    val collapsed: Boolean = true,
)

object PreparationPreferences {
    const val PREFERENCE_KEY: String = "preparation.preference"

    @JvmStatic
    fun read(settings: SettingsRepository): PreparationPreference =
        parse(settings.getSetting(PREFERENCE_KEY))

    @JvmStatic
    fun write(settings: SettingsRepository, preference: PreparationPreference) {
        if (preference == PreparationPreference.SHOW_STANDARD)
            settings.removeSetting(PREFERENCE_KEY)
        else settings.putSetting(PREFERENCE_KEY, preference.name)
    }

    @JvmStatic
    fun parse(value: String?): PreparationPreference =
        PreparationPreference.entries.firstOrNull { it.name == value }
            ?: PreparationPreference.SHOW_STANDARD

    /**
     * Resolves the level and visibility. A per-workout [override] always wins, so a user who hides
     * suggestions can still open them for one workout. When the preferred level is not offered for
     * this workout (a marathon has no Extended), the nearest lighter offered level is used.
     */
    @JvmStatic
    fun resolve(
        preference: PreparationPreference,
        override: PreparationLevel?,
        offered: List<PreparationLevel>,
    ): PreparationChoice {
        if (override != null) return PreparationChoice(nearest(override, offered), visible = true)
        return when (preference) {
            PreparationPreference.SHOW_STANDARD ->
                PreparationChoice(nearest(PreparationLevel.STANDARD, offered), visible = true)
            PreparationPreference.QUICK_BY_DEFAULT ->
                PreparationChoice(nearest(PreparationLevel.QUICK, offered), visible = true)
            PreparationPreference.HIDE -> PreparationChoice(PreparationLevel.SKIP, visible = false)
        }
    }

    private fun nearest(
        level: PreparationLevel,
        offered: List<PreparationLevel>,
    ): PreparationLevel {
        if (level in offered) return level
        return PreparationLevel.entries
            .filter { it.ordinal < level.ordinal && it in offered }
            .maxByOrNull { it.ordinal } ?: PreparationLevel.SKIP
    }
}

enum class PreparationStatus {
    NOT_STARTED,
    PARTIALLY_COMPLETED,
    COMPLETED,
    SKIPPED,
}

/**
 * Lightweight progress for the preparation of one workout (owner decision D-4).
 *
 * It records only the user's choices: the level picked for this workout, the items ticked, items
 * replaced and whether preparation was skipped. It is keyed by [workoutKey], so progress for a
 * different workout is ignored rather than applied. It never completes the workout, never counts
 * towards adherence or records, and an absent record simply means "not started". Kept in the
 * settings table (see [PreparationProgressStore]); no new table or schema change.
 */
data class PreparationProgress(
    val discipline: PreparationDiscipline,
    val workoutKey: String,
    val override: PreparationLevel? = null,
    val completedItems: Set<String> = emptySet(),
    val skipped: Boolean = false,
    /** Item ID → replacement catalogue exercise ID chosen by the user. */
    val replacements: Map<String, String> = emptyMap(),
    /**
     * Item ID → the user's own repetitions or seconds for a checklist item (Part 9E). Warm-up set
     * loads are edited in the set form instead, because only recorded sets are evidence.
     */
    val adjustments: Map<String, Int> = emptyMap(),
    /** The requested length of a generated session, so its preparation stays proportionate. */
    val sessionMinutes: Int? = null,
    /** Explicit equipment selection for this generated session. */
    val rowerConfirmed: Boolean = false,
) {
    init {
        require(workoutKey.isNotBlank())
        require(adjustments.values.all { it in 1..600 })
        require(sessionMinutes == null || sessionMinutes in 5..240)
    }

    /** Shows preparation again after "Skip"; ticks made before skipping are kept. */
    fun resume(): PreparationProgress = copy(skipped = false)

    fun adjust(itemId: String, value: Int): PreparationProgress =
        copy(adjustments = adjustments + (itemId to value.coerceIn(1, 600)))

    fun complete(itemId: String): PreparationProgress =
        copy(completedItems = completedItems + itemId, skipped = false)

    fun undo(itemId: String): PreparationProgress = copy(completedItems = completedItems - itemId)

    fun skip(): PreparationProgress = copy(skipped = true)

    fun choose(level: PreparationLevel): PreparationProgress = copy(override = level)

    fun replace(itemId: String, catalogueId: String): PreparationProgress =
        copy(replacements = replacements + (itemId to catalogueId))

    /**
     * Status against the regenerated [plan]. Warm-up-set items count as done only from actually
     * recorded warm-up sets ([recordedWarmUpExercises]), never from a tick, so a suggestion is
     * never confused with recorded work.
     */
    fun status(
        plan: PreparationPlan,
        recordedWarmUpExercises: Set<String> = emptySet(),
    ): PreparationStatus {
        if (skipped || plan.level == PreparationLevel.SKIP) return PreparationStatus.SKIPPED
        if (plan.items.isEmpty()) return PreparationStatus.NOT_STARTED
        val done =
            plan.items.count { item ->
                val sets = item.warmUpSets
                if (sets != null) sets.exerciseId in recordedWarmUpExercises
                else item.id in completedItems
            }
        return when (done) {
            0 -> PreparationStatus.NOT_STARTED
            plan.items.size -> PreparationStatus.COMPLETED
            else -> PreparationStatus.PARTIALLY_COMPLETED
        }
    }
}

/**
 * Compact, versioned text form of [PreparationProgress] for the settings table. Unknown versions,
 * malformed text and unknown levels are ignored (null or dropped), so a newer or corrupted value
 * can never break a workout.
 */
object PreparationProgressCodec {
    private const val VERSION = "v1"

    @JvmStatic
    fun encode(progress: PreparationProgress): String =
        listOf(
                VERSION,
                "d=" + progress.discipline.name,
                "k=" + escape(progress.workoutKey),
                "o=" + (progress.override?.name ?: ""),
                "s=" + if (progress.skipped) "1" else "0",
                "c=" + progress.completedItems.sorted().joinToString(",") { escape(it) },
                "r=" +
                    progress.replacements.entries
                        .sortedBy { it.key }
                        .joinToString(",") { escape(it.key) + ":" + escape(it.value) },
                // Added in Part 9E. Older readers ignore unknown fields, so v1 is kept.
                "a=" +
                    progress.adjustments.entries
                        .sortedBy { it.key }
                        .joinToString(",") { escape(it.key) + ":" + it.value },
                "m=" + (progress.sessionMinutes?.toString() ?: ""),
                "rower=" + if (progress.rowerConfirmed) "1" else "0",
            )
            .joinToString(";")

    @JvmStatic
    fun decode(text: String?): PreparationProgress? {
        if (text == null) return null
        val parts = text.split(';')
        if (parts.firstOrNull() != VERSION) return null
        val fields = HashMap<String, String>()
        for (part in parts.drop(1)) {
            val at = part.indexOf('=')
            if (at <= 0) return null
            fields[part.substring(0, at)] = part.substring(at + 1)
        }
        val discipline =
            PreparationDiscipline.entries.firstOrNull { it.name == fields["d"] } ?: return null
        val key = unescape(fields["k"] ?: return null)?.takeIf { it.isNotBlank() } ?: return null
        val override = PreparationLevel.entries.firstOrNull { it.name == fields["o"] }
        val completed =
            fields["c"]
                .orEmpty()
                .split(',')
                .filter { it.isNotEmpty() }
                .mapNotNull { unescape(it) }
                .toSet()
        val replacements =
            fields["r"]
                .orEmpty()
                .split(',')
                .filter { it.isNotEmpty() }
                .mapNotNull { pair ->
                    val at = pair.indexOf(':')
                    if (at <= 0) null
                    else {
                        val item = unescape(pair.substring(0, at))
                        val target = unescape(pair.substring(at + 1))
                        if (item == null || target == null) null else item to target
                    }
                }
                .toMap()
        val adjustments =
            fields["a"]
                .orEmpty()
                .split(',')
                .filter { it.isNotEmpty() }
                .mapNotNull { pair ->
                    val at = pair.indexOf(':')
                    val item = if (at <= 0) null else unescape(pair.substring(0, at))
                    val value = if (at <= 0) null else pair.substring(at + 1).toIntOrNull()
                    if (item == null || value == null || value !in 1..600) null else item to value
                }
                .toMap()
        val minutes = fields["m"]?.toIntOrNull()?.takeIf { it in 5..240 }
        return PreparationProgress(
            discipline,
            key,
            override,
            completed,
            fields["s"] == "1",
            replacements,
            adjustments,
            minutes,
            discipline == PreparationDiscipline.STRENGTH && fields["rower"] == "1",
        )
    }

    private fun escape(value: String): String {
        val out = StringBuilder()
        for (c in value) {
            if (c.isLetterOrDigit() && c.code < 128 || c == '-' || c == '_' || c == '.')
                out.append(c)
            else
                for (b in c.toString().encodeToByteArray()) {
                    val v = b.toInt() and 0xff
                    out.append('%').append(HEX[v shr 4]).append(HEX[v and 15])
                }
        }
        return out.toString()
    }

    private fun unescape(value: String): String? {
        val bytes = ArrayList<Byte>()
        var i = 0
        while (i < value.length) {
            val c = value[i]
            if (c == '%') {
                if (i + 2 >= value.length) return null
                val hi = HEX.indexOf(value[i + 1].uppercaseChar())
                val lo = HEX.indexOf(value[i + 2].uppercaseChar())
                if (hi < 0 || lo < 0) return null
                bytes.add(((hi shl 4) or lo).toByte())
                i += 3
            } else {
                if (c == ';' || c == ',' || c == ':' || c == '=') return null
                for (b in c.toString().encodeToByteArray()) bytes.add(b)
                i++
            }
        }
        return bytes.toByteArray().decodeToString()
    }

    private const val HEX = "0123456789ABCDEF"
}

/**
 * Keeps at most one in-progress preparation record per discipline in the settings table, so storage
 * stays bounded. Reading progress for a different workout returns a fresh record.
 */
object PreparationProgressStore {
    @JvmStatic
    fun key(discipline: PreparationDiscipline): String =
        "preparation.progress." + discipline.name.lowercase()

    @JvmStatic
    fun read(
        settings: SettingsRepository,
        discipline: PreparationDiscipline,
        workoutKey: String,
    ): PreparationProgress {
        val stored = PreparationProgressCodec.decode(settings.getSetting(key(discipline)))
        return if (
            stored != null && stored.discipline == discipline && stored.workoutKey == workoutKey
        )
            stored
        else PreparationProgress(discipline, workoutKey)
    }

    @JvmStatic
    fun write(settings: SettingsRepository, progress: PreparationProgress) {
        settings.putSetting(key(progress.discipline), PreparationProgressCodec.encode(progress))
    }

    /** Called when the workout finishes or is discarded; preparation leaves no history. */
    @JvmStatic
    fun clear(settings: SettingsRepository, discipline: PreparationDiscipline) {
        settings.removeSetting(key(discipline))
    }

    /**
     * Clears the stored record unless it belongs to one of [liveKeys] (workouts that can still be
     * resumed). Corrupt or unreadable records are removed too. Returns true when a record was
     * removed. This keeps at most one record per discipline and never applies stale progress.
     */
    @JvmStatic
    fun clearUnless(
        settings: SettingsRepository,
        discipline: PreparationDiscipline,
        liveKeys: Set<String>,
    ): Boolean {
        val raw = settings.getSetting(key(discipline)) ?: return false
        val stored = PreparationProgressCodec.decode(raw)
        if (stored != null && stored.discipline == discipline && stored.workoutKey in liveKeys)
            return false
        settings.removeSetting(key(discipline))
        return true
    }
}
