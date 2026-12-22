package org.racedaydreams.storage

class JdbcSeasonRepositoryTest : SeasonRepositoryContract() {
    override fun database(): SqlDatabase = JdbcDatabase("jdbc:sqlite::memory:")
}
