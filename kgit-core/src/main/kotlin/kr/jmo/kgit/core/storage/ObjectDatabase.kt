package kr.jmo.kgit.core.storage

import kr.jmo.kgit.core.Oid
import kr.jmo.kgit.core.objects.*
import okio.Buffer
import okio.GzipSink
import okio.GzipSource
import okio.buffer
import java.nio.file.Path
import kotlin.io.path.*

class ObjectDatabase(private val gitDir: GitDirectory) {

    fun write(obj: GitObject): Oid {
        val serialized = obj.serialize()
        val oid = obj.oid
        val objectPath = gitDir.getObjectPath(oid.sha)

        if (objectPath.exists()) {
            return oid
        }

        val compressed = compress(serialized)
        objectPath.parent.createDirectories()
        objectPath.writeBytes(compressed)

        return oid
    }

    fun read(oid: Oid): Result<GitObject> = runCatching {
        val objectPath = gitDir.getObjectPath(oid.sha)

        if (!objectPath.exists()) {
            throw ObjectNotFoundException(oid)
        }

        val compressed = objectPath.readBytes()
        val decompressed = decompress(compressed)

        parseObject(decompressed, oid)
    }

    fun exists(oid: Oid): Boolean {
        val objectPath = gitDir.getObjectPath(oid.sha)
        return objectPath.exists()
    }

    private fun compress(data: ByteArray): ByteArray {
        val buffer = Buffer()
        val gzipSink = GzipSink(buffer).buffer()
        gzipSink.write(data)
        gzipSink.close()
        return buffer.readByteArray()
    }

    private fun decompress(data: ByteArray): ByteArray {
        val buffer = Buffer()
        buffer.write(data)
        val gzipSource = GzipSource(buffer).buffer()
        val result = gzipSource.readByteArray()
        gzipSource.close()
        return result
    }

    private fun parseObject(data: ByteArray, expectedOid: Oid): GitObject {
        val nullIndex = data.indexOf(0)
        if (nullIndex == -1) {
            throw InvalidObjectException(expectedOid, "Missing null byte in object header")
        }

        val header = String(data, 0, nullIndex)
        val content = data.copyOfRange(nullIndex + 1, data.size)

        val parts = header.split(" ", limit = 2)
        if (parts.size != 2) {
            throw InvalidObjectException(expectedOid, "Invalid object header format")
        }

        val typeString = parts[0]
        val size = parts[1].toIntOrNull()
            ?: throw InvalidObjectException(expectedOid, "Invalid size in header")

        if (content.size != size) {
            throw InvalidObjectException(
                expectedOid,
                "Content size mismatch: expected $size, got ${content.size}"
            )
        }

        val objectType = ObjectType.fromString(typeString)
            ?: throw InvalidObjectException(expectedOid, "Unknown object type: $typeString")

        return when (objectType) {
            ObjectType.Blob -> parseBlob(content, data, expectedOid)
            ObjectType.Tree -> parseTree(content, data, expectedOid)
            ObjectType.Commit -> parseCommit(content, data, expectedOid)
            ObjectType.Tag -> parseTag(content, data, expectedOid)
        }
    }

    private fun parseBlob(content: ByteArray, fullData: ByteArray, expectedOid: Oid): Blob {
        val blob = Blob.from(content)
        verifyOid(blob, expectedOid)
        return blob
    }

    private fun parseTree(content: ByteArray, fullData: ByteArray, expectedOid: Oid): Tree {
        val entries = mutableListOf<TreeEntry>()
        var offset = 0

        while (offset < content.size) {
            val spaceIndex = findByteFrom(content, ' '.code.toByte(), offset)
            if (spaceIndex == -1) break

            val modeString = String(content, offset, spaceIndex - offset)
            val mode = FileMode.from(modeString)
                ?: throw InvalidObjectException(expectedOid, "Invalid file mode: $modeString")

            offset = spaceIndex + 1

            val nullIndex = findByteFrom(content, 0, offset)
            if (nullIndex == -1) {
                throw InvalidObjectException(expectedOid, "Missing null byte after name")
            }

            val name = String(content, offset, nullIndex - offset)
            offset = nullIndex + 1

            if (offset + 20 > content.size) {
                throw InvalidObjectException(expectedOid, "Truncated SHA-1 in tree entry")
            }

            val shaBytes = content.copyOfRange(offset, offset + 20)
            val shaHex = shaBytes.joinToString("") { "%02x".format(it) }
            val entryOid = Oid(shaHex)
            offset += 20

            entries.add(TreeEntry(mode, name, entryOid))
        }

        val tree = Tree.from(entries)
        verifyOid(tree, expectedOid)
        return tree
    }

    private fun findByteFrom(data: ByteArray, byte: Byte, fromIndex: Int): Int {
        for (i in fromIndex until data.size) {
            if (data[i] == byte) return i
        }
        return -1
    }

    private fun parseCommit(content: ByteArray, fullData: ByteArray, expectedOid: Oid): Commit {
        throw NotImplementedError("Commit parsing not yet implemented")
    }

    private fun parseTag(content: ByteArray, fullData: ByteArray, expectedOid: Oid): Tag {
        throw NotImplementedError("Tag parsing not yet implemented")
    }

    private fun verifyOid(obj: GitObject, expectedOid: Oid) {
        if (obj.oid != expectedOid) {
            throw CorruptedObjectException(
                expectedOid,
                "OID mismatch: expected ${expectedOid.sha}, got ${obj.oid.sha}"
            )
        }
    }
}

class ObjectNotFoundException(val oid: Oid) : Exception("Object not found: ${oid.sha}")

class InvalidObjectException(val oid: Oid, message: String) : Exception("Invalid object ${oid.sha}: $message")

class CorruptedObjectException(val oid: Oid, message: String) : Exception("Corrupted object ${oid.sha}: $message")
