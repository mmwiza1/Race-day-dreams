package org.racedaydreams.storage

class AppleDreamJourneyRepositoryTest : DreamJourneyRepositoryContract() {
    override fun database(): SqlDatabase = AppleSqliteDatabase(":memory:")
}
