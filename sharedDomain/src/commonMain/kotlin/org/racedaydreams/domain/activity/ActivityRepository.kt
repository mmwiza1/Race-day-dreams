package org.racedaydreams.domain.activity

import org.racedaydreams.domain.health.HealthImportRepository
import org.racedaydreams.domain.time.*

/** Existing typed persistence boundary; platform owns IO and transactions. */
interface ActivityRepository : HealthImportRepository {
    fun activitySummaries(): List<ActivityRecord>

    fun activityDetail(id: String): ActivityRecord?

    fun coachingActivities(today: LocalDate): List<ActivityRecord>

    fun activitySummaryPage(before: Instant?, afterId: String?, limit: Int): List<ActivityRecord>

    fun upsertManualActivity(activity: ActivityRecord)

    fun reviewDuplicateRun(activityId: String, otherId: String, choice: DuplicateRunChoice?)

    fun deleteReviewedLocalDuplicate(activityId: String, otherId: String)

    fun deleteActivity(id: String)

    /**
     * UX26-002: the user deletes a saved run from any source. An imported run is remembered by its
     * stable provider record ID so later imports (incremental or full-history) never restore it;
     * nothing is deleted from the external provider. Derived records go with it.
     */
    fun deleteRun(id: String): Unit = throw UnsupportedOperationException("deleteRun")

    /**
     * UX26-002: corrects the distance and/or moving time of a run entered or recorded in the app.
     * Imported runs stay as the provider reports them. Best efforts are recalculated.
     */
    fun correctRun(id: String, distanceMetres: Double?, movingTime: Duration?): Unit =
        throw UnsupportedOperationException("correctRun")

    fun saveActivityNotes(id: String, notes: String?, rpe: Double?)

    fun assignShoe(activityId: String, shoeId: String?)
}
