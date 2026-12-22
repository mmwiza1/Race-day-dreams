package org.racedaydreams.storage

class AppleSeasonRepositoryTest : SeasonRepositoryContract() {
    override fun database(): SqlDatabase = AppleSqliteDatabase(":memory:")
}
