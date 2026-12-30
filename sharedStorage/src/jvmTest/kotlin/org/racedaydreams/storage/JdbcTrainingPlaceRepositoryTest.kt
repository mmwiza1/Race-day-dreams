package org.racedaydreams.storage

class JdbcTrainingPlaceRepositoryTest : TrainingPlaceRepositoryContract() {
    override fun database(): SqlDatabase = JdbcDatabase("jdbc:sqlite::memory:")
}
