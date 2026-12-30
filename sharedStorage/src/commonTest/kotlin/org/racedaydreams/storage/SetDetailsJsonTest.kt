package org.racedaydreams.storage

import kotlin.test.*
import kotlinx.serialization.json.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/** 0.24 Part 7D: optional set details are additive, strict and never change older payloads. */
class SetDetailsJsonTest {
    private val exercise =
        StrengthExercise(
            "lat-pulldown",
            "Lat Pulldown",
            StrengthExercise.Region.UPPER,
            StrengthExercise.Mode.WEIGHTED,
            true,
            StrengthExercise.MeasurementProfile.LOAD_REPS,
        )

    private val plain = StrengthSession.SetEntry("plain", 10, 50.0, null, false, null, null, 2.0)

    private val detailed =
        StrengthSession.SetEntry("drop", 8, 40.0, null, false, null, null, 1.0)
            .withDetails(
                "Pin 7",
                true,
                ExerciseConventions.Count.STANDARD,
                ExerciseConventions.Load.TOTAL,
            )

    private fun session(vararg sets: StrengthSession.SetEntry) =
        StrengthSession(
            "s",
            Instants.ofEpochSecond(1794218400),
            Offsets.ofTotalSeconds(0),
            Durations.ofMinutes(30),
            null,
            null,
            listOf(StrengthSession.ExerciseSets(exercise, sets.toList())),
        )

    @Test
    fun setsWithoutDetailsEncodeExactlyAsBefore0_24() {
        val encoded = StrengthEvidenceJson.encodeSession(session(plain))
        val set =
            Json.parseToJsonElement(encoded)
                .jsonObject["exercises"]!!
                .jsonArray[0]
                .jsonObject["sets"]!!
                .jsonArray[0]
                .jsonObject
        assertEquals(
            setOf("id", "reps", "kg", "rpe", "warmUp", "seconds", "metres", "rir"),
            set.keys,
        )
        assertFalse(plain.hasDetails())
        assertEquals(session(plain), StrengthEvidenceJson.decodeSession(encoded))
        assertEquals(session(plain), StrengthEvidenceJson.decodeAcceptedSession(encoded))
        val fingerprint = PortableLegacyStrengthFingerprint.input(session(plain))
        assertFalse("dropSet" in fingerprint)
    }

    @Test
    fun detailsRoundTripThroughEveryStrengthCodec() {
        val actual = session(plain, detailed)
        val encoded = StrengthEvidenceJson.encodeSession(actual)
        assertEquals(actual, StrengthEvidenceJson.decodeSession(encoded))
        assertEquals(actual, StrengthEvidenceJson.decodeAcceptedSession(encoded))
        val back = StrengthEvidenceJson.decodeSession(encoded).exercises()[0].sets()[1]
        assertEquals("Pin 7", back.setting())
        assertTrue(back.dropSet())
        assertEquals(ExerciseConventions.Load.TOTAL, back.loadBasis())
        assertEquals(40.0, back.kilograms())
        assertTrue(
            "\"dropSet\":\"true\"" in PortableLegacyStrengthFingerprint.input(actual) ||
                "dropSet" in PortableLegacyStrengthFingerprint.input(actual)
        )
    }

    @Test
    fun allMarchConfigurationsRoundTripWithAnUnconfiguredLegacySet() {
        val exercise = ExerciseCatalog.definition("overhead-march")!!.exercise()
        val sets =
            ExerciseConfigurations.of(exercise.id()).map { config ->
                SetDetailsPolicy.stamp(
                    exercise.id(),
                    plain.copy(id = config.id),
                    null,
                    false,
                    null,
                    config.id,
                )
            } + plain
        val actual =
            StrengthSession(
                "march",
                Instants.ofEpochSecond(1794218400),
                Offsets.ofTotalSeconds(0),
                Durations.ofMinutes(30),
                null,
                null,
                listOf(StrengthSession.ExerciseSets(exercise, sets)),
            )
        val encoded = StrengthEvidenceJson.encodeSession(actual)
        assertEquals(actual, StrengthEvidenceJson.decodeSession(encoded))
        assertEquals(actual, StrengthEvidenceJson.decodeAcceptedSession(encoded))
        assertNull(
            StrengthEvidenceJson.decodeSession(encoded)
                .exercises()
                .single()
                .sets()
                .last()
                .configuration()
        )
    }

    @Test
    fun malformedOrUnknownDetailsAreRejected() {
        val encoded = StrengthEvidenceJson.encodeSession(session(detailed))
        for ((from, to) in
            listOf(
                "\"loadBasis\":\"TOTAL\"" to "\"loadBasis\":\"KILOS\"",
                "\"dropSet\":true" to "\"dropSet\":\"yes\"",
                "\"setting\":\"Pin 7\"" to "\"setting\":7",
                "\"setting\":\"Pin 7\"" to "\"band\":\"red\"",
            )) {
            assertTrue(from in encoded, from)
            val bad = encoded.replace(from, to)
            assertFailsWith<IllegalArgumentException> {
                StrengthEvidenceJson.decodeAcceptedSession(bad)
            }
        }
        assertFailsWith<IllegalArgumentException> {
            StrengthEvidenceJson.decodeSession(encoded.replace("\"Pin 7\"", "\"  \""))
        }
    }

    @Test
    fun domainRulesKeepTheSettingALabelAndProtectWarmUps() {
        assertFailsWith<IllegalArgumentException> {
            plain.withDetails("x".repeat(41), false, null, null)
        }
        assertFailsWith<IllegalArgumentException> {
            plain.withDetails("Red\nBlue", false, null, null)
        }
        assertFailsWith<IllegalArgumentException> {
            StrengthSession.SetEntry("w", 5, 20.0, null, true).withDetails(null, true, null, null)
        }
        assertFailsWith<IllegalArgumentException> {
            StrengthSession.SetEntry("b", 5, 0.0, null, false)
                .withDetails(null, false, null, ExerciseConventions.Load.TOTAL)
        }
        // The setting never changes the recorded load, so records and volume are unaffected.
        val labelled = plain.withDetails("Red band", false, null, null)
        assertEquals(plain.kilograms(), labelled.kilograms())
        assertEquals(plain.id(), labelled.id())
    }

    @Test
    fun configurationRoundTripsAndLeavesOtherSetsUnchanged() {
        // 0.25 Part 8C: an optional equipment configuration, written only when present.
        val configured = detailed.withConfiguration("double-kettlebell")
        val actual = session(plain, configured)
        val encoded = StrengthEvidenceJson.encodeSession(actual)
        assertEquals(actual, StrengthEvidenceJson.decodeSession(encoded))
        assertEquals(actual, StrengthEvidenceJson.decodeAcceptedSession(encoded))
        assertEquals(
            "double-kettlebell",
            StrengthEvidenceJson.decodeSession(encoded).exercises()[0].sets()[1].configuration(),
        )
        assertTrue("configuration" in PortableLegacyStrengthFingerprint.input(actual))
        // Sets without a configuration keep exactly their 0.24 encoding and fingerprint.
        assertEquals(
            PortableLegacyStrengthFingerprint.input(session(plain, detailed)),
            PortableLegacyStrengthFingerprint.input(
                session(plain, detailed.withConfiguration(null))
            ),
        )
        assertFalse("configuration" in StrengthEvidenceJson.encodeSession(session(plain, detailed)))
        assertFailsWith<IllegalArgumentException> { plain.withConfiguration("Not Valid") }
    }

    /** 0.34: several measurements of one effort, including calories as the main one. */
    @Test
    fun otherMeasurementsRoundTripAndAreStrict() {
        val ski = ExerciseCatalog.definition("ski-erg")!!.exercise()
        val calories =
            ExerciseMeasurements.recordedBy(ski, StrengthExercise.MeasurementProfile.CALORIES)
        fun effort(id: String, seconds: Long?, also: SetMeasures?) =
            StrengthSession.SetEntry.measured(id, 0, 0.0, null, false, seconds, null, null, also)
        val saved =
            StrengthSession(
                "s",
                Instants.ofEpochSecond(1794218400),
                Offsets.ofTotalSeconds(0),
                Durations.ofMinutes(30),
                null,
                null,
                listOf(
                    StrengthSession.ExerciseSets(
                        ski,
                        listOf(
                            effort("a", 30, SetMeasures(metres = 141.5, calories = 0)),
                            effort("b", 30, null),
                        ),
                    ),
                    StrengthSession.ExerciseSets(
                        calories,
                        listOf(effort("c", null, SetMeasures(calories = 20, seconds = 65))),
                    ),
                ),
            )
        val text = StrengthEvidenceJson.encodeSession(saved)
        assertEquals(saved, StrengthEvidenceJson.decodeSession(text))
        assertEquals(saved, StrengthEvidenceJson.decodeAcceptedSession(text))
        assertEquals(2, Regex("\"measures\"").findAll(text).count())
        for (bad in
            listOf(
                "\"calories\":\"0\"",
                "\"calories\":0,\"heart\":1",
                "\"calories\":1.5",
            )) assertFails(bad) {
            StrengthEvidenceJson.decodeAcceptedSession(text.replace("\"calories\":0", bad))
        }
    }

    /** 0.41: help is its own fact: never a negative weight, and a band has no kilograms. */
    @Test
    fun helpRoundTripsAndIsNeverWeight() {
        val pullUp = ExerciseCatalog.definition("pull-up")!!.exercise()
        fun with(id: String, help: Assistance) =
            StrengthSession.SetEntry.measured(
                id,
                8,
                0.0,
                null,
                false,
                null,
                null,
                null,
                SetMeasures(assistance = help),
            )
        val saved =
            StrengthSession(
                "s",
                Instants.ofEpochSecond(1794218400),
                Offsets.ofTotalSeconds(0),
                Durations.ofMinutes(30),
                null,
                null,
                listOf(
                    StrengthSession.ExerciseSets(
                        pullUp,
                        listOf(
                            with("a", Assistance(Assistance.Kind.BAND, band = "Green")),
                            with("b", Assistance(Assistance.Kind.MACHINE, 22.5)),
                            with("c", Assistance(Assistance.Kind.BAND)),
                        ),
                    )
                ),
            )
        val text = StrengthEvidenceJson.encodeSession(saved)
        assertEquals(saved, StrengthEvidenceJson.decodeSession(text))
        assertEquals(saved, StrengthEvidenceJson.decodeAcceptedSession(text))
        assertFails { Assistance(Assistance.Kind.BAND, 20.0) }
        assertFails { Assistance(Assistance.Kind.MACHINE, -20.0) }
        assertFails {
            StrengthEvidenceJson.decodeSession(text.replace("\"kg\":22.5", "\"kg\":-22.5"))
        }
    }
}
