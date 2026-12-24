package org.racedaydreams.storage

class JdbcStrengthGoalRepositoryTest : StrengthGoalRepositoryContract() {
    override fun database(): SqlDatabase = JdbcDatabase("jdbc:sqlite::memory:")
}
