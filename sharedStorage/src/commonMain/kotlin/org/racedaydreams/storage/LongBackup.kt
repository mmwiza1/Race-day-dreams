package org.racedaydreams.storage

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.racedaydreams.domain.time.Instant

/**
 * App backups from [BackupEnvelopeJson.LONG_FROM] (C1-20, 0.42). The file is the same document as a
 * smaller one. Only its two long lists, the gym workouts and their recordings, are written and read
 * one row at a time, so that a phone never holds the whole text. The rest keeps the old limit.
 */
internal object LongBackup {
    /** Where the long lists are in the document. */
    private val ROWS =
        setOf(
            listOf("data", "coaching", "strength_sessions"),
            listOf("data", "strengthEngine", "executions"),
        )
    private const val MAX_ROW_BYTES = 16 * 1024 * 1024
    private const val MAX_ROWS = 100_000

    /** A list whose rows are made again each time they are read, and never kept. */
    fun rows(count: Int, row: (Int) -> JsonElement): JsonArray =
        JsonArray(
            object : AbstractList<JsonElement>() {
                override val size = count

                override fun get(index: Int): JsonElement {
                    if (index !in 0 until count) throw IndexOutOfBoundsException("Row $index")
                    return row(index)
                }
            }
        )

    /** Writes the document, then reads all of it back: only a backup that restores is returned. */
    fun write(directory: String, createdAt: Instant, data: JsonObject): BackupStagingFile {
        val file = BackupStagingFile.create(directory, BackupEnvelopeJson.MAX_LONG_BYTES)
        try {
            var size = 0L
            fun append(text: String, seen: (ByteArray) -> Unit = {}) {
                val bytes = text.encodeToByteArray(throwOnInvalidSequence = true)
                size += bytes.size
                if (size > BackupEnvelopeJson.MAX_LONG_BYTES) BackupEnvelopeJson.tooLong()
                seen(bytes)
                for (from in bytes.indices step BackupStagingFile.BLOCK_BYTES) file.append(
                    bytes.copyOfRange(from, minOf(bytes.size, from + BackupStagingFile.BLOCK_BYTES))
                )
            }
            append(BackupEnvelopeJson.opening(createdAt))
            val digest = archiveSha256()
            val hash =
                try {
                    JsonText.write(data) { piece ->
                        append(piece) { digest.update(it, 0, it.size) }
                    }
                    digest.finish().joinToString("") { it.toUByte().toString(16).padStart(2, '0') }
                } finally {
                    digest.close()
                }
            append(BackupEnvelopeJson.closing(hash))
            file.seal()
            inspect(file) { UserBackupDataJson.decode(it, owned = true) }
            return file
        } catch (error: Throwable) {
            try {
                file.close()
            } catch (cleanup: Throwable) {
                error.addSuppressed(cleanup)
            }
            throw error
        }
    }

    /** [source] must stay readable until this returns. */
    fun <T> inspect(
        source: BackupArchiveSource,
        validate: (JsonObject) -> T,
    ): BackupEnvelopeJson.Checked<T> {
        if (source.size > BackupEnvelopeJson.MAX_LONG_BYTES) BackupEnvelopeJson.tooLong()
        val found = Scanner(source).scan()
        return BackupEnvelopeJson.inspect(
            found.rest,
            validate,
            { document ->
                found.lists.entries.fold(document) { all, (at, rows) -> put(all, at, rows) }
            },
        )
    }

    private fun put(parent: JsonObject, path: List<String>, rows: JsonArray): JsonObject {
        val key = path.first()
        val value =
            if (path.size == 1) rows
            else put(parent[key] as? JsonObject ?: return parent, path.drop(1), rows)
        return JsonObject(parent + (key to value))
    }

    private class Found(val rest: ByteArray, val lists: Map<List<String>, JsonArray>)

    /**
     * Finds where each row starts and ends, and copies everything else, with the long lists empty.
     * It judges only brackets and quotation marks. The strict checks then read the rest as a whole,
     * where a repeated name is refused, and each row on its own.
     */
    private class Scanner(private val source: BackupArchiveSource) {
        private var block = ByteArray(0)
        private var blockAt = 0L
        private var at = 0L
        private val size = source.size
        private var rest = ByteArray(1024 * 1024)
        private var kept = 0
        private val lists = linkedMapOf<List<String>, JsonArray>()

        private fun peek(): Int {
            if (at >= size) return -1
            if (at >= blockAt + block.size) {
                block = source.read(at, BackupStagingFile.BLOCK_BYTES)
                blockAt = at
                require(block.isNotEmpty()) { "The backup changed while it was being read." }
            }
            return block[(at - blockAt).toInt()].toInt()
        }

        private fun keep(byte: Int) {
            if (kept == BackupEnvelopeJson.MAX_BYTES) BackupEnvelopeJson.tooLong()
            if (kept == rest.size)
                rest = rest.copyOf(minOf(rest.size * 2, BackupEnvelopeJson.MAX_BYTES))
            rest[kept++] = byte.toByte()
        }

        fun scan(): Found {
            // The names that lead to each open bracket; a list has no name of its own.
            val path = mutableListOf<String?>()
            var name: String? = null
            while (at < size) {
                val byte = peek()
                when (byte.toChar()) {
                    '"' -> {
                        val from = kept
                        text(::keep)
                        // Only a short name can lead to a long list. A value is never followed by
                        // ':'.
                        name =
                            if (kept - from in 3..40) rest.decodeToString(from + 1, kept - 1)
                            else null
                        continue
                    }
                    '{' -> path += name.also { name = null }
                    '[' -> {
                        val here = path.drop(1) + name
                        if (path.isNotEmpty() && here in ROWS) {
                            at++
                            val key = here.map { it!! }
                            require(key !in lists) { "A backup list is repeated." }
                            lists[key] = rows()
                            keep('['.code)
                            keep(']'.code)
                            name = null
                            continue
                        }
                        path += name
                        name = null
                    }
                    '}',
                    ']' -> {
                        path.removeLastOrNull()
                        name = null
                    }
                    ',' -> name = null
                }
                require(path.size <= 32) { "The backup nesting is too deep." }
                keep(byte)
                at++
            }
            return Found(rest.copyOf(kept).also { rest = ByteArray(0) }, lists)
        }

        /** From the opening quotation mark to just after the closing one. */
        private fun text(each: (Int) -> Unit) {
            each(peek())
            at++
            while (true) {
                require(at < size) { "The backup ends too early." }
                val byte = peek()
                each(byte)
                at++
                if (byte == '"'.code) return
                if (byte == '\\'.code) {
                    require(at < size) { "The backup ends too early." }
                    each(peek())
                    at++
                }
            }
        }

        private fun space() {
            while (at < size && peek().toChar() in " \t\r\n") at++
        }

        private fun rows(): JsonArray {
            var starts = LongArray(256)
            var lengths = IntArray(256)
            var count = 0
            space()
            if (peek() == ']'.code) at++
            else
                while (true) {
                    space()
                    val from = at
                    row()
                    require(at - from <= MAX_ROW_BYTES) { "A workout in this backup is too large." }
                    require(count < MAX_ROWS) { "The backup contains too many records." }
                    if (count == starts.size) {
                        starts = starts.copyOf(count * 2)
                        lengths = lengths.copyOf(count * 2)
                    }
                    starts[count] = from
                    lengths[count++] = (at - from).toInt()
                    space()
                    val next = peek()
                    at++
                    if (next == ']'.code) break
                    require(next == ','.code) { "Invalid list in the backup." }
                }
            return rows(count) { read(starts[it], lengths[it]) }
        }

        private fun row() {
            require(peek() == '{'.code) { "Invalid row in the backup." }
            var depth = 0
            while (true) {
                require(at < size) { "The backup ends too early." }
                when (peek().toChar()) {
                    '"' -> {
                        text {}
                        continue
                    }
                    '{',
                    '[' -> depth++
                    '}',
                    ']' -> depth--
                }
                at++
                if (depth == 0) return
            }
        }

        private fun read(from: Long, length: Int): JsonElement {
            val bytes = ByteArray(length)
            var done = 0
            while (done < length) {
                val part =
                    source.read(from + done, minOf(BackupStagingFile.BLOCK_BYTES, length - done))
                require(part.isNotEmpty()) { "The backup changed while it was being read." }
                part.copyInto(bytes, done)
                done += part.size
            }
            // Three brackets are open around a row.
            return BackupEnvelopeJson.strict(bytes, 32 - 4)
        }
    }
}
