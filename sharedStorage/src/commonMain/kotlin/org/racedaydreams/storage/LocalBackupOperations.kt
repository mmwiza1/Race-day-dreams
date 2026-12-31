package org.racedaydreams.storage

import org.racedaydreams.domain.portability.TrackPoint
import org.racedaydreams.domain.storage.DetailRetention
import org.racedaydreams.domain.time.Instant

/**
 * One instance per application database. Keep backup capture and data replacement under the same
 * operation lock.
 */
class LocalBackupOperations(
    private val database: SqlDatabase,
    private val now: () -> Instant,
    private val freshEpoch: () -> String,
) {
    sealed class ReviewedBackup(val version: Int, val createdAt: Instant) {
        abstract val includesRecordings: Boolean
        internal abstract val owner: LocalBackupOperations

        abstract fun close()
    }

    private class ReviewedAppBackup(
        override val owner: LocalBackupOperations,
        val inspected: BackupEnvelopeJson.Checked<UserBackupDataJson.Snapshot>,
    ) : ReviewedBackup(inspected.version, inspected.createdAt) {
        override val includesRecordings = false

        override fun close() = Unit
    }

    private class ReviewedCompleteBackup(
        override val owner: LocalBackupOperations,
        val inspected: InspectedBackupPackage,
    ) : ReviewedBackup(inspected.application.version, inspected.application.createdAt) {
        override val includesRecordings = true

        override fun close() = inspected.close()
    }

    fun reviewApp(bytes: ByteArray): ReviewedBackup =
        ReviewedAppBackup(this, UserBackupDataJson.inspect(bytes))

    fun reviewApp(source: BackupArchiveSource): ReviewedBackup =
        ReviewedAppBackup(this, UserBackupDataJson.inspect(source))

    fun reviewComplete(source: BackupArchiveSource, privateDirectory: String): ReviewedBackup =
        ReviewedCompleteBackup(this, InspectedBackupPackage.inspect(source, privateDirectory))

    /** The host must first obtain explicit confirmation for this reviewed document. */
    fun restoreReviewed(reviewed: ReviewedBackup) {
        require(reviewed.owner === this) {
            "Review the backup in this app session before restoring."
        }
        operations.replace {
            when (reviewed) {
                is ReviewedAppBackup ->
                    SqliteApplicationBackupRestore(database, freshEpoch)
                        .replaceValidated(reviewed.inspected.snapshot)
                is ReviewedCompleteBackup ->
                    SqliteCompleteBackupRestore(database, freshEpoch).replace(reviewed.inspected)
            }
        }
    }

    private val operations = LocalDataOperations()

    private val retention =
        SqliteRetentionPolicy(database, freshEpoch, operations::replacementInProgress)

    fun retentionPreferences(): DetailRetention.Preferences =
        operations.review { SqliteRetentionPreferences(database).load() }

    fun acknowledgeRetention(policy: DetailRetention.Policy) =
        operations.replace { retention.acknowledge(policy, now()) }

    fun previewRetention(policy: DetailRetention.Policy): DetailRetention.Preview =
        operations.review { retention.preview(policy, now()) }

    fun approveRetentionCleanup(preview: DetailRetention.Preview): DetailRetention.Approval =
        operations.review { retention.approve(preview, now()) }

    fun cleanRecordingDetail(approval: DetailRetention.Approval, sessionId: String): Boolean =
        SqliteRecordingDetailCleanup(database, operations).cleanOne(approval, sessionId, now())

    fun importGpx(segments: List<List<TrackPoint>>): String =
        operations.replace { SqliteGpxImport(database, now, freshEpoch).importTrack(segments) }

    fun recordingInventory(): SqliteRecordingInventory.Inventory =
        operations.review { SqliteRecordingInventory(database).inspect() }

    fun writeApp(privateDirectory: String, write: (ByteArray) -> Unit) {
        operations.backup {
            SqliteApplicationBackup(database).write(privateDirectory, now(), write)
        }
    }

    fun writeComplete(privateDirectory: String, write: (ByteArray) -> Unit) {
        operations.backup {
            val file = SqliteCompleteBackup(database).export(privateDirectory, now())
            try {
                val size = file.size
                var offset = 0L
                while (offset < size) {
                    val bytes = file.read(offset, BackupStagingFile.BLOCK_BYTES)
                    write(bytes)
                    offset += bytes.size
                }
            } catch (error: Throwable) {
                try {
                    file.close()
                } catch (close: Throwable) {
                    error.addSuppressed(close)
                }
                throw error
            }
            file.close()
        }
    }
}
