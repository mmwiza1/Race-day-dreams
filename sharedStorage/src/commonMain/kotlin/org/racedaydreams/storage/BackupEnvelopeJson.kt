package org.racedaydreams.storage

import kotlin.jvm.JvmStatic
import kotlinx.serialization.json.*
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.storage.StoredJson.exactLong
import org.racedaydreams.storage.StoredJson.string

/** A refusal whose message is written for the person restoring; nothing has been changed. */
class RestoreRefusedException(message: String) : IllegalArgumentException(message)

/**
 * Supported root1–22 file envelope. A COMPLETE snapshot validator is mandatory: this boundary does
 * not implement replacement, raw archive restoration, consent or section-level graph validation.
 * Platform file adapters must bound their reads before constructing this byte array.
 */
object BackupEnvelopeJson {
    const val FORMAT = "race-day-dreams-backup"
    const val VERSION = 22
    const val MAX_BYTES = 32 * 1024 * 1024

    /** A whole file, whose long lists are written and read one row at a time ([LongBackup]). */
    const val MAX_LONG_BYTES = 128L * 1024 * 1024

    /** From here the lists go row by row: far below [MAX_BYTES], as whole copies need memory. */
    internal const val LONG_FROM = 12L * 1024 * 1024
    private const val MAX_STRING_CHARACTERS = 1024 * 1024

    data class Checked<T>(val version: Int, val createdAt: Instant, val snapshot: T)

    fun <T> inspect(bytes: ByteArray, validateSnapshot: (JsonObject) -> T): Checked<T> =
        inspect(bytes, validateSnapshot) { it }

    internal fun <T> inspect(
        bytes: ByteArray,
        validateSnapshot: (JsonObject) -> T,
        complete: (JsonObject) -> JsonObject,
    ): Checked<T> {
        accept(bytes.size <= MAX_BYTES) { "The backup exceeds the supported 32 MiB limit." }
        val envelope = complete(envelope(bytes))
        accept(envelope.keys == BASE_KEYS || envelope.keys == BASE_KEYS + INTEGRITY) {
            "This backup contains missing or unsupported envelope fields."
        }
        accept(envelope.string("format") == FORMAT) { "This is not a Race Day Dreams backup." }
        val version = envelope.exactLong("version")
        accept(version in 1..VERSION.toLong()) {
            "This backup version is not supported by this app."
        }
        val data = envelope["data"] as? JsonObject ?: invalid("data object")
        // 0.27 PA26-015: backups written from 0.27 carry a SHA-256 of their data. Older backups
        // have none and are still accepted. A mismatch rejects the whole file: no partial restore.
        checkIntegrity(envelope)
        for ((minimum, sections) in requiredSections) {
            if (version >= minimum)
                for (section in sections) accept(section in data) {
                    "This backup is missing its $section section."
                }
        }
        val createdAt = StoredInstant.parse(envelope.string("createdAt"))
        return Checked(version.toInt(), createdAt, validateSnapshot(data))
    }

    /** The text of the file is let go when this returns: the checks that follow need the memory. */
    private fun envelope(bytes: ByteArray): JsonObject = strict(bytes, 32)

    internal fun strict(bytes: ByteArray, depth: Int): JsonObject {
        // Android JSONTokener accepts one UTF-8 BOM at the beginning of an imported document.
        val text = bytes.decodeToString(throwOnInvalidSequence = true).removePrefix("\uFEFF")
        complexity(text)
        StoredJsonSyntax(text, depth, Int.MAX_VALUE, MAX_STRING_CHARACTERS, ::invalid).validate()
        return Json.parseToJsonElement(text) as? JsonObject ?: invalid("root object")
    }

    /**
     * Capture a consistent bounded snapshot first; bytes are returned only after full validation.
     * [data] is let go once it is written: reading the file back needs the memory.
     */
    fun encode(
        data: () -> JsonObject,
        createdAt: Instant,
        validateSnapshot: (JsonObject) -> Unit,
    ): ByteArray {
        val bytes = write(data(), createdAt)
        inspect(bytes, validateSnapshot)
        return bytes
    }

    internal fun tooLong(): Nothing =
        throw RestoreRefusedException(
            "The backup exceeds the supported ${MAX_LONG_BYTES / 1024 / 1024} MiB limit."
        )

    /** The document of [write] around its data, for a file that is written in pieces. */
    internal fun opening(createdAt: Instant) =
        "{\"format\":\"$FORMAT\",\"version\":$VERSION,\"createdAt\":\"$createdAt\",\"data\":"

    internal fun closing(sha256: String) = ",\"$INTEGRITY\":\"sha256:$sha256\"}"

    private fun write(data: JsonObject, createdAt: Instant): ByteArray {
        val envelope = buildJsonObject {
            put("format", FORMAT)
            put("version", VERSION)
            put("createdAt", createdAt.toString())
            put("data", data)
            put(INTEGRITY, integrityOf(data))
        }
        return JsonText.encode(envelope, MAX_BYTES) {
            throw RestoreRefusedException("The backup exceeds the supported 32 MiB limit.")
        }
    }

    private inline fun accept(condition: Boolean, message: () -> String) {
        if (!condition) throw RestoreRefusedException(message())
    }

    const val INTEGRITY = "integrity"
    private val BASE_KEYS = setOf("format", "version", "createdAt", "data")

    /**
     * The integrity value for a data section, of its text as this app writes it. Spacing in a file
     * does not matter, because a file is read before its value is checked.
     */
    @JvmStatic fun integrityOf(data: JsonElement): String = "sha256:" + sha256(data)

    /** Rejects a whole document whose data no longer matches its integrity value, if it has one. */
    @JvmStatic
    fun checkIntegrity(documentText: String) {
        val envelope = Json.parseToJsonElement(documentText.removePrefix("\uFEFF")) as? JsonObject
        if (envelope != null) checkIntegrity(envelope)
    }

    private fun checkIntegrity(envelope: JsonObject) {
        val expected = envelope[INTEGRITY] ?: return
        val data = envelope["data"] as? JsonObject ?: invalid("data object")
        val matches =
            expected is JsonPrimitive && expected.isString && expected.content == integrityOf(data)
        if (!matches) reportRejected("integrity")
        accept(matches) {
            "This backup has been changed or damaged since it was created, so it was not restored."
        }
    }

    /**
     * 0.27: records that a backup was refused before anything was replaced. Only the category is
     * kept: never file names, contents or counts. Best effort; never affects the restore result.
     */
    @JvmStatic
    fun reportRejected(category: String) =
        org.racedaydreams.domain.diagnostics.Diagnostics.record(
            org.racedaydreams.domain.diagnostics.DiagnosticSubsystem.PERSISTENCE,
            "backup_validate",
            org.racedaydreams.domain.diagnostics.DiagnosticOutcome.FAILED,
            trigger = "user",
            errorCategory = category,
            recoveryAction = "existing-data-left-in-place",
        )

    private fun sha256(element: JsonElement): String {
        val digest = archiveSha256()
        try {
            JsonText.write(element) {
                val bytes = it.encodeToByteArray()
                digest.update(bytes, 0, bytes.size)
            }
            return digest.finish().joinToString("") { it.toUByte().toString(16).padStart(2, '0') }
        } finally {
            digest.close()
        }
    }

    private val requiredSections =
        listOf(
            2 to listOf("coaching"),
            3 to listOf("development"),
            4 to listOf("strengthState", "gymProgramming"),
            6 to listOf("support"),
            7 to listOf("release08"),
            8 to listOf("strengthEngine"),
            9 to listOf("strengthProgramming"),
            10 to listOf("gymTools"),
            11 to listOf("achievements"),
            12 to listOf("bodyMeasurements"),
            13 to listOf("detailRetention"),
            14 to listOf("climbing"),
            15 to listOf("season"),
            16 to listOf("strengthGoals"),
            17 to listOf("structureTemplates"),
            20 to listOf("trainingPlaces", "exerciseNames"),
            21 to listOf("importedWorkouts"),
            22 to listOf("dreamJourneys"),
        )

    /** Same original root budgets; standalone gym limits must not narrow whole-backup support. */
    private fun complexity(text: String) {
        var quoted = false
        var escaped = false
        var depth = 0
        var structuralTokens = 0
        var stringLength = 0
        for (value in text) {
            if (quoted) {
                require(++stringLength <= MAX_STRING_CHARACTERS) {
                    "A backup text field is too large."
                }
                if (escaped) escaped = false
                else if (value == '\\') escaped = true else if (value == '"') quoted = false
            } else
                when (value) {
                    '"' -> {
                        quoted = true
                        stringLength = 0
                    }
                    '{',
                    '[' -> {
                        require(++depth <= 32) { "The backup nesting is too deep." }
                        structuralTokens++
                    }
                    '}',
                    ']' -> {
                        require(--depth >= 0) { "The backup has unbalanced JSON structure." }
                        structuralTokens++
                    }
                    ',',
                    ':' -> structuralTokens++
                }
            require(structuralTokens <= 2000000) { "The backup contains too many records." }
        }
        require(!quoted && depth == 0) { "The backup is truncated." }
    }

    private fun invalid(detail: String): Nothing =
        throw IllegalArgumentException("Invalid backup JSON: $detail.")
}
