package org.racedaydreams.storage
class AppleImportedWorkoutsTest : ImportedWorkoutsContract() {
    override fun database(): SqlDatabase = AppleSqliteDatabase(":memory:")
}
