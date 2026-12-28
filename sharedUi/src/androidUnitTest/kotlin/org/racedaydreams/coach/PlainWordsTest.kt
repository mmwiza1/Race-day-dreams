package org.racedaydreams.coach

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** UX-10: words the app uses for its own workings stay out of what the athlete reads. */
class PlainWordsTest {
    private val root =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle").exists() }

    private val internal =
        Regex(
            "canonical|provenance|\\bretained\\b|preserved prescription|programme identity|" +
                "\\brevisions?\\b|been invented|evidence channels|exercise catalogue|\\bsnapshot\\b|" +
                "validate and replace|authored programme|deterministic|heuristic|staged evidence",
            RegexOption.IGNORE_CASE,
        )

    /** Checks for programming mistakes, text stored with a record, and logs: none is shown. */
    private val notShown =
        Regex(
            """\b(requireNotNull|checkNotNull|require|check|error)\(|reason = |Log\.|SELECT |identity"""
        )

    @Test
    fun screensUseTheAthletesWords() {
        val found =
            listOf(
                    "sharedUi/src/commonMain/kotlin",
                    "sharedUi/src/iosMain/kotlin",
                    "app/src/main/java/org/racedaydreams/coach",
                )
                .flatMap { path ->
                    File(root, path).walkTopDown().filter { it.extension == "kt" }.toList()
                }
                .flatMap { file ->
                    val lines = file.readLines()
                    lines.mapIndexedNotNull { i, line ->
                        val code = line.trim()
                        if (
                            code.startsWith("*") ||
                                code.startsWith("/") ||
                                code.startsWith("import")
                        )
                            return@mapIndexedNotNull null
                        val shown =
                            Regex(""""((?:[^"\\]|\\.)*)"""")
                                .findAll(code)
                                .map {
                                    it.groupValues[1].replace(Regex("""\$\{[^}]*\}|\$\w+"""), "")
                                }
                                .filter { ' ' in it.trim() && internal.containsMatchIn(it) }
                                .toList()
                        val before =
                            lines.subList((i - 2).coerceAtLeast(0), i + 1).joinToString(" ")
                        if (shown.isEmpty() || notShown.containsMatchIn(before)) null
                        else "${file.name}:${i + 1} ${shown.first()}"
                    }
                }
        assertEquals(emptyList(), found)
    }
}
