package org.racedaydreams.storage

class AppleStrengthGoalRepositoryTest : StrengthGoalRepositoryContract() {
    override fun database(): SqlDatabase = AppleSqliteDatabase(":memory:")
}
