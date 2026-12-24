package org.racedaydreams.storage
class AppleHealthSignalsTest : HealthSignalsContract() {
    override fun database(): SqlDatabase = AppleSqliteDatabase(":memory:")
}
