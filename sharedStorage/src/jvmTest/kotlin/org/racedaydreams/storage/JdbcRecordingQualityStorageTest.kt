package org.racedaydreams.storage

class JdbcRecordingQualityStorageTest : RecordingQualityStorageContract() {
    override fun database(): SqlDatabase = JdbcDatabase("jdbc:sqlite::memory:")
}
