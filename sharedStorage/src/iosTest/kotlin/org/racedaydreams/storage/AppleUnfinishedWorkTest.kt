package org.racedaydreams.storage

class AppleUnfinishedWorkTest : UnfinishedWorkContract() {
    override fun database(): SqlDatabase = AppleSqliteDatabase(":memory:")
}
