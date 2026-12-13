package org.racedaydreams.domain.strength

import java.io.File
import java.security.MessageDigest
import kotlin.test.*

/** Every built-in exercise's artwork exists as a packaged resource, and nothing is orphaned. */
class GuideArtworkResourcesTest {
    private val drawables = File("../app/src/main/res/drawable-nodpi")

    @Test
    fun everyCatalogueArtworkResolvesToExactlyOnePackagedImage() {
        assertTrue(drawables.isDirectory, drawables.absolutePath)
        val files = drawables.listFiles()!!.map { it.name }.filter { it.startsWith("guide_") }
        assertEquals(
            files.size,
            files.map { it.substringBeforeLast('.') }.toSet().size,
            "duplicate",
        )
        val packaged = files.map { it.substringBeforeLast('.') }.toSet()
        val used = mutableSetOf<String>()
        for (exercise in ExerciseCatalog.exercises()) {
            val asset = TechniqueIllustrations.forExercise(exercise.id())!!.asset()
            assertTrue(asset in packaged, "${exercise.id()} -> $asset")
            used += asset
            val configurations = ExerciseConfigurations.of(exercise.id())
            val configurationAssets =
                configurations.map {
                    val artwork = assertNotNull(it.artwork, it.id)
                    assertTrue(artwork.asset() in packaged, it.id)
                    assertFalse(it.instructions.isNullOrBlank(), it.id)
                    artwork.asset()
                }
            assertEquals(configurationAssets.size, configurationAssets.toSet().size, exercise.id())
            used += configurationAssets
        }
        val routines = packaged - used
        // Assets not used by a catalogue exercise must belong to a guided routine, not be orphans.
        for (asset in routines) {
            assertTrue(
                File("../app/src/main")
                    .walkTopDown()
                    .filter {
                        it.isFile &&
                            (it.extension == "kt" ||
                                it.extension == "java" ||
                                it.extension == "xml")
                    }
                    .any { it.readText().contains(asset) } ||
                    File("src/commonMain")
                        .walkTopDown()
                        .filter { it.isFile }
                        .any { it.readText().contains(asset) },
                "Orphan artwork $asset",
            )
        }
    }

    @Test
    fun productionBirdDogIsUnchangedFromTheReleasedApp() {
        val bytes = File(drawables, "guide_bird_dog.webp").readBytes()
        val sha =
            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") {
                "%02x".format(it)
            }
        assertEquals("2fea131ea0c3a0a0823b3543d79c27c3a34dfd3d204a8db8fc99db4a8dbf5197", sha)
    }

    @Test
    fun developmentArtworkAndReviewsAreNeverPackaged() {
        val builds =
            File("..")
                .listFiles()!!
                .filter { it.isDirectory }
                .flatMap { dir ->
                    dir.listFiles()!!.filter { it.name.startsWith("build.gradle") }
                } + File("..").listFiles()!!.filter { it.name.startsWith("build.gradle") }
        assertTrue(builds.isNotEmpty())
        for (build in builds) {
            // Comments may cite a docs path; no build instruction may package one.
            val code = build.readLines().map { it.substringBefore("//") }
            assertTrue(code.none { it.contains("docs/") || it.contains("docs\"") }, build.path)
        }
        val res = File("../app/src/main")
        assertTrue(
            res.walkTopDown().none {
                it.name.endsWith(".png") && it.path.contains("drawable-nodpi")
            }
        )
    }
}
