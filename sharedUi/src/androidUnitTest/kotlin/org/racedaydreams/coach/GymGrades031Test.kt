package org.racedaydreams.coach

import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.racedaydreams.coach.climbing.*
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.storage.*

/** 0.31: choosing, renaming and deleting a gym's own grades, through the shared coordinator. */
class GymGrades031Test {
    private val now = Instant.parse("2026-12-20T18:00:00Z")
    private val blue = GymGrade("blue", "Blue", GymColour.BLUE)
    private val hall = GymScale("hall", "The Hall", listOf(blue, GymGrade("comp", "Comp")))
    private var ids = 0

    private fun world(block: (SharedBoulderingCoordinator, SqlDatabase) -> Unit) {
        val db = JdbcDatabase("jdbc:sqlite::memory:")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            ApplicationSchema.open(db) {
                ApplicationSchema.NewInstallation(now.toString(), "gym-grades")
            }
            val model =
                SharedBoulderingCoordinator(
                    db,
                    scope,
                    { now },
                    { ZoneOffset.UTC },
                    { "id-${ids++}" },
                    Dispatchers.Unconfined,
                )
            block(model, db)
        } finally {
            scope.cancel()
            db.close()
        }
    }

    @Test
    fun nothingIsSavedBeforeTheKeptScalesAreRead() = world { model, db ->
        GymScaleSettings.save(SqliteSettings(db), GymScales(listOf(hall)))
        model.saveScale(hall.copy(id = "other", name = "Other"))
        assertEquals(listOf("hall"), GymScaleSettings.read(SqliteSettings(db)).scales.map { it.id })
        model.refresh()
        model.saveScale(hall.copy(id = "other", name = "Other"))
        assertEquals(2, GymScaleSettings.read(SqliteSettings(db)).scales.size)
    }

    @Test
    fun aRenamedGradeRenamesItsUnnamedProjectAndDeletingKeepsIt() = world { model, db ->
        model.refresh()
        model.saveScale(hall)
        model.preferScale("hall")
        assertEquals("The Hall", model.state.value.scales.preferred?.name)
        model.createProject("", null, "", "", hall.ref(blue))
        assertEquals("Blue project", model.state.value.projects.single().title)
        model.saveScale(hall.copy(grades = listOf(blue.copy(name = "Navy"))))
        assertEquals("Navy project", model.state.value.projects.single().title)
        model.deleteScale("hall")
        assertNull(model.state.value.scales.preferredId)
        assertEquals("Navy project", SqliteSeason(db).projects().single().title)
    }

    @Test
    fun choosingAStandardSystemLeavesTheGymScaleKept() = world { model, _ ->
        model.refresh()
        model.saveScale(hall)
        model.preferScale("hall")
        model.setGradeSystem(GradeSystem.FONTAINEBLEAU)
        assertNull(model.state.value.scales.preferredId)
        assertEquals(1, model.state.value.scales.scales.size)
        assertEquals(GradeSystem.FONTAINEBLEAU, model.state.value.gradeSystem)
    }

    @Test
    fun aRecordedGradeStaysSelectableAfterItsScaleIsGone() {
        val ref = hall.ref(blue)
        for (scales in
            listOf(
                GymScales(),
                GymScales(listOf(hall.copy(grades = listOf(GymGrade("comp", "Comp"))))),
                GymScales(listOf(hall)),
            )) {
            val pick = GradePick.of(null, ref, GradeSystem.V_SCALE, scales)
            assertEquals(ref, pick.gym(GradePick.choices(scales, ref)))
            assertNull(pick.grade())
        }
    }

    @Test
    fun gymGradesAreNeverShownAsAConversion() {
        val v5 = ClimbingGrade(GradeSystem.V_SCALE, "V5")
        val scales = GymScales(listOf(hall))
        assertEquals("Blue", gradeText(null, hall.ref(blue), GradeSystem.FONTAINEBLEAU, scales))
        assertTrue("≈" in gradeText(v5, null, GradeSystem.FONTAINEBLEAU, scales))
        val chosen = scales.copy(preferredId = "hall")
        assertEquals("V5", gradeText(v5, null, GradeSystem.FONTAINEBLEAU, chosen))
    }
}
