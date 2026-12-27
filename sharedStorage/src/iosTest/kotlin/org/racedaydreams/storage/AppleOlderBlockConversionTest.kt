package org.racedaydreams.storage

class AppleOlderBlockConversionTest : OlderBlockConversionContract() {
    override fun database(): SqlDatabase = AppleSqliteDatabase(":memory:")
}
