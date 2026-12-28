package org.racedaydreams.coach.application

import org.racedaydreams.domain.TrainingStrategy
import org.racedaydreams.domain.UserProfile
import org.racedaydreams.domain.settings.SettingsRepository
import org.racedaydreams.storage.SqliteAthleteProfile

/** Profile persistence/eligibility rules, separate from lifecycle-owned draft debouncing. */
class ProfileOperations(
    private val profiles: SqliteAthleteProfile,
    private val settings: SettingsRepository,
) {
    fun save(profile: UserProfile, eligible: Boolean) {
        val retainingPerformance =
            profiles.load()?.preferences()?.strategy() == TrainingStrategy.PERFORMANCE
        require(
            profile.preferences().strategy() != TrainingStrategy.PERFORMANCE ||
                eligible ||
                retainingPerformance
        ) {
            "Your recent running does not support choosing Performance yet. Review your baseline or choose another strategy. Your saved goal is unchanged."
        }
        profiles.save(UserProfile(profile.raceGoal(), profile.preferences(), eligible))
        settings.putSetting("baseline.reviewed", "true")
    }

    fun saveDraft(json: String) {
        profiles.saveDraft(json)
    }

    fun clearDraft() {
        profiles.clearDraft()
    }
}
