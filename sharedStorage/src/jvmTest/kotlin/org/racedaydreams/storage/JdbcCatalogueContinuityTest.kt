package org.racedaydreams.storage

class JdbcCatalogueContinuityTest : CatalogueContinuityRepositoryContract() {
    override fun database(): SqlDatabase = JdbcDatabase("jdbc:sqlite::memory:")
}
