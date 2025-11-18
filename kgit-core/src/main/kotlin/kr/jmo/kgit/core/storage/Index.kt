package kr.jmo.kgit.core.storage

import kr.jmo.kgit.core.Oid
import kr.jmo.kgit.core.objects.FileMode
import java.nio.file.Path
import java.nio.file.attribute.FileTime
import kotlin.io.path.*

data class IndexEntry(
    val mode: FileMode,
    val oid: Oid,
    val path: String,
    val fileSize: Long,
    val mtime: FileTime
) : Comparable<IndexEntry> {
    override fun compareTo(other: IndexEntry): Int = path.compareTo(other.path)
}

class Index(private val gitDir: GitDirectory) {
    private val indexFile: Path = gitDir.gitDir.resolve("index")
    private val entries: MutableMap<String, IndexEntry> = mutableMapOf()

    init {
        if (indexFile.exists()) {
            load()
        }
    }

    fun add(entry: IndexEntry) {
        entries[entry.path] = entry
    }

    fun remove(path: String) {
        entries.remove(path)
    }

    fun get(path: String): IndexEntry? = entries[path]

    fun contains(path: String): Boolean = entries.containsKey(path)

    fun listAll(): List<IndexEntry> = entries.values.sortedBy { it.path }

    fun isEmpty(): Boolean = entries.isEmpty()

    fun size(): Int = entries.size

    fun write(): Result<Unit> = runCatching {
        val sortedEntries = listAll()

        val content = buildString {
            appendLine("KGIT_INDEX_V1")
            appendLine(sortedEntries.size)

            sortedEntries.forEach { entry ->
                appendLine("${entry.mode.octal} ${entry.oid.sha} ${entry.fileSize} ${entry.mtime.toMillis()} ${entry.path}")
            }
        }

        indexFile.writeText(content)
    }

    fun clear() {
        entries.clear()
    }

    private fun load() {
        val lines = indexFile.readLines()
        if (lines.isEmpty()) return

        val header = lines[0]
        if (header != "KGIT_INDEX_V1") {
            throw InvalidIndexException("Unsupported index version: $header")
        }

        val entryCount = lines[1].toIntOrNull()
            ?: throw InvalidIndexException("Invalid entry count")

        entries.clear()

        for (i in 2 until minOf(lines.size, 2 + entryCount)) {
            val parts = lines[i].split(" ", limit = 5)
            if (parts.size != 5) continue

            val mode = FileMode.from(parts[0]) ?: continue
            val oid = Oid(parts[1])
            val fileSize = parts[2].toLongOrNull() ?: continue
            val mtimeMillis = parts[3].toLongOrNull() ?: continue
            val path = parts[4]

            val entry = IndexEntry(
                mode = mode,
                oid = oid,
                path = path,
                fileSize = fileSize,
                mtime = FileTime.fromMillis(mtimeMillis)
            )

            entries[path] = entry
        }
    }
}

class InvalidIndexException(message: String) : Exception(message)
