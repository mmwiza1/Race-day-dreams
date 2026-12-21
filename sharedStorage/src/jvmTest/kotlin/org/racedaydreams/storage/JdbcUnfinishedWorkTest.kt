package org.racedaydreams.storage

class JdbcUnfinishedWorkTest : UnfinishedWorkContract() {
    override fun database(): SqlDatabase = JdbcDatabase("jdbc:sqlite::memory:")
}
