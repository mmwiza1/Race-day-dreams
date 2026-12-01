package org.racedaydreams.storage

class AppleRecordingQualityStorageTest : RecordingQualityStorageContract() {
    override fun database(): SqlDatabase = AppleSqliteDatabase(":memory:")
}
