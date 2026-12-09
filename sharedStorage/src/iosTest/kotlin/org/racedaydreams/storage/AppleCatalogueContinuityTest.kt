package org.racedaydreams.storage

class AppleCatalogueContinuityTest : CatalogueContinuityRepositoryContract() {
    override fun database(): SqlDatabase = AppleSqliteDatabase(":memory:")
}
