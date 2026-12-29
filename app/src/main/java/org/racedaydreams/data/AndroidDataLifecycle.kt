package org.racedaydreams.data

import android.content.Context
import android.os.Looper
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.charset.CharacterCodingException
import java.time.Clock
import java.util.UUID
import org.racedaydreams.storage.BackupArchiveSource
import org.racedaydreams.storage.BackupEnvelopeJson
import org.racedaydreams.storage.BackupStagingFile
import org.racedaydreams.storage.RestoreRefusedException
import org.racedaydreams.storage.SqliteDataLifecycle

/**
 * Backups, restores and detail clean-up for this app's database: one shared owner, so two of them
 * never overlap. The rules are the shared ones, the same as on iPhone; Android adds only streams.
 */
object AndroidDataLifecycle {
    @Volatile private var owner: SqliteDataLifecycle? = null

    fun of(context: Context): SqliteDataLifecycle =
        owner
            ?: synchronized(this) {
                owner ?: create(context.applicationContext).also { owner = it }
            }

    private fun create(app: Context) =
        SqliteDataLifecycle(
            AndroidSqlConnection.forApplication(app),
            app.cacheDir.path,
            { UUID.randomUUID().toString() },
            { UUID.randomUUID().toString() },
            { databaseBytes(app) },
        )

    /** About right only: SQLite can grow or shrink its working files at any time. */
    fun databaseBytes(context: Context): Long {
        val file = context.getDatabasePath(ProfileDatabase.NAME)
        return listOf("", "-wal", "-shm").sumOf { File(file.path + it).length() }
    }
}

private fun requireIo() =
    check(Looper.myLooper() != Looper.getMainLooper()) {
        "Backup files must be handled on an IO thread."
    }

private fun BackupArchiveSource.copyTo(output: OutputStream) {
    var offset = 0L
    while (offset < size) {
        val bytes = read(offset, BackupStagingFile.BLOCK_BYTES)
        output.write(bytes)
        offset += bytes.size
    }
    output.flush()
}

/** Keeps a private copy while [use] reads it: an archive is checked before anything is replaced. */
private fun InputStream.asArchive(context: Context, use: (BackupArchiveSource) -> Unit) {
    val copy = File.createTempFile("restore-", ".zip", context.cacheDir)
    try {
        copy.outputStream().use { output ->
            val block = ByteArray(BackupStagingFile.BLOCK_BYTES)
            var total = 0L
            while (true) {
                val count = read(block)
                if (count < 0) break
                total += count
                require(total <= BackupStagingFile.MAX_BYTES) { "This backup is too large." }
                output.write(block, 0, count)
            }
        }
        RandomAccessFile(copy, "r").use { file ->
            use(
                object : BackupArchiveSource {
                    override val size = file.length()

                    override fun read(offset: Long, maximum: Int): ByteArray {
                        val bytes = ByteArray(minOf(maximum.toLong(), size - offset).toInt())
                        file.seek(offset)
                        file.readFully(bytes)
                        return bytes
                    }
                }
            )
        }
    } finally {
        copy.delete()
    }
}

/** The app backup: one JSON document without raw GPS points. Call from IO. */
class BackupManager @JvmOverloads constructor(context: Context, clock: Clock = Clock.systemUTC()) {
    private val lifecycle = AndroidDataLifecycle.of(context)
    private val now = clock::instant

    /** Nothing is written to [output] until the whole backup exists. */
    @Throws(IOException::class)
    fun exportTo(output: OutputStream) {
        requireIo()
        try {
            lifecycle.withApplicationBackup(now()) {
                output.write(it)
                output.flush()
            }
        } catch (invalid: IllegalArgumentException) {
            throw IOException(
                "Your local data could not be exported. No backup was completed.",
                invalid,
            )
        }
    }

    /** Replaces the app's data, or leaves all of it as it was. */
    @Throws(IOException::class)
    fun restoreFrom(input: InputStream) {
        requireIo()
        val bytes = input.readBounded()
        try {
            lifecycle.restoreApplication(bytes)
        } catch (refused: RestoreRefusedException) {
            throw IOException(refused.message, refused)
        } catch (invalid: RuntimeException) {
            // SQLite failures are about this phone, not about the file.
            if (invalid is android.database.SQLException) throw invalid
            BackupEnvelopeJson.reportRejected("validation")
            throw IOException(INVALID, invalid)
        } catch (invalid: CharacterCodingException) {
            throw IOException("The backup is not valid UTF-8 text.", invalid)
        }
    }

    private fun InputStream.readBounded(): ByteArray {
        val bytes = java.io.ByteArrayOutputStream()
        val block = ByteArray(8192)
        while (true) {
            val count = read(block)
            if (count < 0) return bytes.toByteArray()
            if (bytes.size() + count > BackupEnvelopeJson.MAX_BYTES)
                throw IOException("The backup exceeds the supported 32 MiB limit.")
            bytes.write(block, 0, count)
        }
    }
}

private const val INVALID =
    "This backup is incomplete or invalid. Your existing data was not replaced."

/** The app backup and every raw recording in one ZIP. Call from IO. */
class CompleteBackup(private val context: Context) {
    private val lifecycle = AndroidDataLifecycle.of(context)

    fun exportTo(output: OutputStream) {
        requireIo()
        lifecycle.withCompleteBackup(java.time.Instant.now()) { it.copyTo(output) }
    }

    fun restoreFrom(input: InputStream) {
        requireIo()
        input.asArchive(context, lifecycle::restoreCompleteBackup)
    }
}

/** Raw recordings only. A restore adds what is missing and never replaces a recording. */
class RecordingArchive(private val context: Context) {
    private val lifecycle = AndroidDataLifecycle.of(context)

    fun exportTo(output: OutputStream) {
        requireIo()
        lifecycle.withRecordingArchive { it.copyTo(output) }
    }

    fun restoreFrom(input: InputStream) {
        requireIo()
        input.asArchive(context, lifecycle::restoreRecordingArchive)
    }
}
