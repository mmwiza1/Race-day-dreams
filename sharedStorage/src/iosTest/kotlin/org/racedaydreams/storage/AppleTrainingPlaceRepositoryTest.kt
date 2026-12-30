package org.racedaydreams.storage

class AppleTrainingPlaceRepositoryTest : TrainingPlaceRepositoryContract() {
    override fun database(): SqlDatabase = AppleSqliteDatabase(":memory:")
}
