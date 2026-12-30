package org.racedaydreams.coach

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 0.38: docs/UI_DESIGN_STANDARDS.md, "Forms", checked against the screens' source, so a new form
 * cannot quietly bring back its own field, a typed date or chips that touch each other.
 */
class FormStandardTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle").exists() }

    private val screens =
        listOf("sharedUi/src/commonMain/kotlin", "sharedUi/src/iosMain/kotlin", "app/src/main/java")
            .flatMap { File(root, it).walkTopDown().filter { file -> file.extension == "kt" } }

    private fun uses(pattern: Regex, allowed: Set<String> = emptySet()): List<String> =
        screens
            .filter { it.name !in allowed }
            .flatMap { file ->
                file.readLines().mapIndexedNotNull { i, line ->
                    "${file.name}:${i + 1}"
                        .takeIf {
                            pattern.containsMatchIn(line) && !line.trimStart().startsWith("import")
                        }
                }
            }

    @Test
    fun everyTextFieldIsTheSharedOne() {
        assertTrue(screens.size > 100, "The screens were not found")
        assertEquals(
            emptyList(),
            uses(
                Regex("""\b(OutlinedTextField|TextField|BasicTextField|EditText)\("""),
                // The field itself, the live set table's cells and the exercise search box.
                setOf("CoachForm.kt", "StrengthSetTable.kt", "ExerciseLibraryControls.kt"),
            ),
        )
    }

    @Test
    fun datesAreChosenNeverTyped() {
        assertEquals(emptyList(), uses(Regex(""""[^"]*(YYYY-MM-DD|(?i:dd/mm/yyyy))""")))
        assertEquals(
            emptyList(),
            uses(Regex("""\b(DatePicker|DatePickerDialog)\("""), setOf("CoachDateField.kt")),
        )
    }

    /**
     * 0.40, C1-29: sentences the campaign found that describe the app's workings, not the training.
     */
    @Test
    fun sentencesThatWereNotPlainDoNotComeBack() {
        val words =
            screens +
                File(root, "sharedDomain/src/commonMain/kotlin").walkTopDown().filter {
                    it.extension == "kt"
                }
        val refused =
            listOf(
                "No neighbouring conflict",
                "available evidence;",
                "Measurement changes",
                "not medical readiness advice",
                "Available-sample HR",
                "Pace unavailable",
            )
        assertEquals(
            emptyList(),
            words.flatMap { file ->
                val source = file.readText()
                refused.filter { it in source }.map { "${file.name}: $it" }
            },
        )
    }

    @Test
    fun wrappedChipsAndButtonsKeepSpaceBetweenLines() {
        val touching =
            screens.flatMap { file ->
                val source = file.readText()
                Regex("""\bFlowRow\s*(\(|\{)""")
                    .findAll(source)
                    .filter { found ->
                        found.groupValues[1] == "{" ||
                            "verticalArrangement" !in arguments(source, found.range.last)
                    }
                    .map {
                        "${file.name}:${source.take(it.range.first).count { c -> c == '\n' } + 1}"
                    }
            }
        assertEquals(emptyList(), touching)
    }

    /** UI-08: a radio circle never touches its label. */
    @Test
    fun radioAndTickRowsKeepSpaceBeforeTheirLabel() {
        val touching =
            screens.flatMap { file ->
                val lines = file.readLines()
                lines.indices
                    .filter {
                        val line = lines[it].trimStart()
                        // A tick box with its own press keeps a 48 dp target; one in a pressed row
                        // does not.
                        line.startsWith("RadioButton(") ||
                            line.startsWith("Checkbox(") &&
                                Regex("onCheckedChange = null|, null[,)]")
                                    .containsMatchIn(
                                        lines.subList(it, minOf(it + 5, lines.size)).joinToString()
                                    )
                    }
                    .filter { i ->
                        val row = lines.subList(maxOf(0, i - 20), i)
                        val opened =
                            row.subList(row.indexOfLast { "Row(" in it }.coerceAtLeast(0), row.size)
                        opened.none { "spacedBy(" in it } &&
                            lines.getOrNull(i + 1)?.contains("padding(start") != true
                    }
                    .map { "${file.name}:${it + 1}" }
            }
        assertEquals(emptyList(), touching)
    }

    private fun arguments(source: String, open: Int): String {
        var depth = 0
        for (i in open until source.length) {
            if (source[i] == '(') depth++
            if (source[i] == ')' && --depth == 0) return source.substring(open, i)
        }
        return source.substring(open)
    }
}
