package org.racedaydreams.storage

class JdbcDreamJourneyRepositoryTest : DreamJourneyRepositoryContract() {
    override fun database(): SqlDatabase = JdbcDatabase("jdbc:sqlite::memory:")
}
