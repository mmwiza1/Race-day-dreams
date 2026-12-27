package org.racedaydreams.storage

class JdbcOlderBlockConversionTest : OlderBlockConversionContract() {
    override fun database(): SqlDatabase = JdbcDatabase("jdbc:sqlite::memory:")
}
