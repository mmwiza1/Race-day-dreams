package org.racedaydreams.storage
class JdbcHealthSignalsTest : HealthSignalsContract() {
    override fun database(): SqlDatabase = JdbcDatabase("jdbc:sqlite::memory:")
}
