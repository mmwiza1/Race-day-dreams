package org.racedaydreams.domain.preparation

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseMetadata
import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.ExerciseMetadata.Role
import org.racedaydreams.domain.strength.ExerciseMetadataCatalog
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.strength.PreparationCatalogue026
import org.racedaydreams.domain.strength.StrengthExercise

/**
 * Which catalogue exercises may be used as preparation, and for what (0.26 Part 9B).
 *
 * Derived from existing catalogue metadata rather than a new taxonomy:
 * - role `DYNAMIC_MOBILITY` → mobility, except two whole-pattern movements used as rehearsal;
 * - role `STATIC_STRETCH` → after-session stretching only;
 * - a short curated list of low-load strength exercises → activation at a low dose;
 * - a short curated list of bodyweight patterns → rehearsal;
 * - selected cardio entries → general raise.
 *
 * Regions come from each exercise's existing primary and secondary [BodyArea]s, so there is no
 * second anatomical system. Experience comes from the catalogue suitability. Equipment comes from
 * the catalogue requirement. A future catalogue addition (for example, the D-5 running drills) is
 * supported by adding its ID to [curated]; nothing else changes.
 */
object PreparationSuitability {
    enum class Use {
        GENERAL_RAISE,
        DYNAMIC_MOBILITY,
        ACTIVATION,
        REHEARSAL,
        POST_SESSION_STRETCH,
    }

    /** One suitable exercise. */
    class Entry(
        val id: String,
        val use: Use,
        /** Moves across the floor; unsuitable on a treadmill or in a small space. */
        val travelling: Boolean,
        /**
         * Demanding or coordination-heavy. Never chosen for beginners or returning runners, and
         * never before a recovery run.
         */
        val advanced: Boolean,
        /** Performed lying or kneeling on the floor; avoided before a run outdoors. */
        val floor: Boolean,
    ) {
        val metadata: ExerciseMetadata
            get() = ExerciseMetadataCatalog.require(id)

        val exercise: StrengthExercise
            get() = ExerciseCatalog.definition(id)!!.exercise()

        val areas: Set<BodyArea>
            get() = metadata.primaryAreas() + metadata.secondaryAreas()

        fun appropriateFor(experience: GymProgramme.Experience): Boolean =
            !(advanced && experience == GymProgramme.Experience.BEGINNER) &&
                metadata.suitability().appropriateFor(experience)

        fun availableWith(equipment: Set<ExerciseMetadata.Equipment>): Boolean =
            metadata.equipment().availableWith(equipment)
    }

    private val rehearsal =
        setOf(
            "bodyweight-squat",
            "bodyweight-forward-lunge",
            "bodyweight-lateral-lunge",
            "bodyweight-walking-lunge",
            "bodyweight-good-morning",
            "inchworm",
        )

    private val raise =
        setOf(
            "air-bike",
            "high-knees",
            "rowing-machine",
            "stationary-bike",
            "step-jack",
            "jumping-jack",
        )

    private val activation =
        setOf(
            "a-march",
            "a-skip",
            "b-skip",
            "carioca",
            "ankling",
            "band-pull-apart",
            "banded-clamshell",
            "banded-glute-bridge",
            "bird-dog",
            "bodyweight-tibialis-raise",
            "clamshell",
            "dead-bug",
            "glute-bridge",
            "lateral-band-walk",
            "prone-y-raise",
            "scapular-pull-up",
            "scapular-push-up",
            "short-foot-exercise",
            "single-leg-calf-raise-bodyweight",
            "single-leg-glute-bridge",
            "supported-hip-airplane",
        )

    private val travelling =
        setOf(
            "a-skip",
            "b-skip",
            "carioca",
            "ankling",
            "bodyweight-walking-lunge",
            "walking-knee-hug",
            "walking-quad-stretch",
            "lateral-band-walk",
            "inchworm",
            "worlds-greatest-stretch",
        )

    private val advanced =
        setOf(
            "high-knees",
            "bodyweight-cossack-squat",
            "supported-hip-airplane",
            "inchworm",
            "a-skip",
            "b-skip",
            "carioca",
        )

    /** Curated additions to the role-derived classification, by ID. */
    private val curated: Map<String, Use> =
        rehearsal.associateWith { Use.REHEARSAL } +
            raise.associateWith { Use.GENERAL_RAISE } +
            activation.associateWith { Use.ACTIVATION }

    private val entries: Map<String, Entry> by lazy {
        val out = LinkedHashMap<String, Entry>()
        for (definition in ExerciseCatalog.definitions()) {
            val id = definition.exercise().id()
            if (ExerciseCatalog.legacyDuplicateOf(id) != null) continue
            val metadata = ExerciseMetadataCatalog.find(id) ?: continue
            val use =
                curated[id]
                    ?: when {
                        Role.DYNAMIC_MOBILITY in metadata.roles() -> Use.DYNAMIC_MOBILITY
                        Role.STATIC_STRETCH in metadata.roles() -> Use.POST_SESSION_STRETCH
                        else -> null
                    }
                    ?: continue
            out[id] = Entry(id, use, id in travelling, id in advanced, id in floorBased)
        }
        out
    }

    private val floorBased =
        setOf(
            "cat-cow",
            "quadruped-thoracic-rotation",
            "open-book-rotation",
            "lying-windshield-wipers",
            "ninety-ninety-hip-switch",
            "adductor-rockback",
            "bird-dog",
            "dead-bug",
            "glute-bridge",
            "single-leg-glute-bridge",
            "banded-glute-bridge",
            "clamshell",
            "banded-clamshell",
            "prone-y-raise",
            "scapular-push-up",
            "half-kneeling-ankle-rock",
        )

    @JvmStatic fun all(): Collection<Entry> = entries.values

    @JvmStatic fun find(id: String?): Entry? = if (id == null) null else entries[id]

    @JvmStatic fun use(id: String?): Use? = find(id)?.use

    /** The new running drills are curated by the running policy, separate from lift preparation. */
    internal fun isRunningDrill(id: String): Boolean =
        id != "rowing-machine" && PreparationCatalogue026.find(id) != null

    /** The curated IDs, for catalogue consistency tests. */
    internal fun curatedIds(): Set<String> = curated.keys

    internal fun travellingIds(): Set<String> = travelling

    internal fun advancedIds(): Set<String> = advanced

    /**
     * Candidates for [use] that suit the given context, ranked by overlap with [areas] (primary
     * areas count double), then by catalogue order for determinism.
     */
    @JvmStatic
    fun candidates(
        use: Use,
        areas: Set<BodyArea>,
        experience: GymProgramme.Experience,
        equipment: Set<ExerciseMetadata.Equipment>,
        allowTravelling: Boolean = true,
        allowFloor: Boolean = true,
    ): List<Entry> {
        val ranked =
            entries.values
                .filter {
                    it.use == use &&
                        it.id != "b-skip" &&
                        it.appropriateFor(experience) &&
                        it.availableWith(equipment) &&
                        (allowTravelling || !it.travelling) &&
                        (allowFloor || !it.floor)
                }
                .map { entry ->
                    val primary = entry.metadata.primaryAreas().count { it in areas }
                    val secondary = entry.metadata.secondaryAreas().count { it in areas }
                    entry to primary * 2 + secondary
                }
        val matching = ranked.filter { it.second > 0 }
        return (matching.ifEmpty { if (areas.isEmpty()) ranked else emptyList() })
            .withIndex()
            .sortedWith(
                compareByDescending<IndexedValue<Pair<Entry, Int>>> { it.value.second }
                    .thenBy { it.index }
            )
            .map { it.value.first }
    }
}
