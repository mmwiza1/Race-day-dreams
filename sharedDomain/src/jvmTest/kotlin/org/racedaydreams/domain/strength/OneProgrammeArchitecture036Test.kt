package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * ARCH-02: there is one strength programme generator, and nothing in the released code can create
 * an older six-week block. Read from the source, so that a new route cannot appear unnoticed.
 */
class OneProgrammeArchitecture036Test {
    private val root = File("..")
    private val production =
        listOf(
                "app/src/main",
                "sharedDomain/src/commonMain",
                "sharedDomain/src/iosMain",
                "sharedStorage/src/commonMain",
                "sharedStorage/src/iosMain",
                "sharedUi/src/commonMain",
                "sharedUi/src/iosMain",
                "sharedUi/src/androidMain",
                "sharedHealth/src/commonMain",
                "domain/src/main",
                "iosApp",
            )
            .map { root.resolve(it) }
            .filter { it.exists() }
            .flatMap { it.walkTopDown().toList() }
            .filter { it.extension in setOf("kt", "java", "swift") }

    private fun filesMatching(pattern: String): Set<String> {
        val expression = Regex(pattern)
        return production
            .filter { expression.containsMatchIn(it.readText()) }
            .map { it.name }
            .toSet()
    }

    @Test
    fun theScanReadsTheReleasedCode() {
        assertTrue(production.size > 400, "Only ${production.size} files were read.")
        assertTrue(production.any { it.name == "StrengthProgrammeGenerator.kt" })
    }

    @Test
    fun onlyReadersOfSavedDataBuildAnOlderBlock() =
        assertEquals(
            setOf(
                "GymProgramme.kt",
                "GymProgrammeStore.java",
                "LegacyGymProgrammePayloadJson.kt",
                "GymAssociationJson.java",
                "GymAssociationDecisionJson.kt",
            ),
            filesMatching("""(?<![A-Za-z.])GymProgramme(\.Session)?\(""") +
                filesMatching("""class GymProgramme\("""),
        )

    @Test
    fun onlyABackupRestoreWritesAnOlderBlock() =
        assertEquals(
            setOf("GymProgrammeStore.java", "SqliteArchiveBackupRestore.kt"),
            filesMatching("""INSERT (OR \w+ )?INTO gym_(current|plan_versions)""") +
                filesMatching("""insert(OrThrow)?\(\s*"gym_(current|plan_versions)""""),
        )

    @Test
    fun oneClassGeneratesStrengthProgrammes() {
        assertEquals(
            setOf("StrengthProgrammeGenerator.kt"),
            filesMatching("""(class|object) \w*(Gym|Strength|Hyrox|HYROX)\w*Generator\b"""),
        )
        for (removed in
            listOf(
                "GymProgrammeGenerator",
                "GymPlanEditor",
                "GymProgrammeOperations",
            )) assertEquals(emptySet(), filesMatching("""\b(Shared)?$removed\b"""), removed)
    }
}
