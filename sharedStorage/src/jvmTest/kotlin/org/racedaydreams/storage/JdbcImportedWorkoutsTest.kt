package org.racedaydreams.storage
class JdbcImportedWorkoutsTest : ImportedWorkoutsContract() {
    override fun database(): SqlDatabase = JdbcDatabase("jdbc:sqlite::memory:")
}
