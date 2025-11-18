package kr.jmo.kgit.core.objects

import kr.jmo.kgit.core.Oid
import java.nio.ByteBuffer

data class TreeEntry(
    val mode: FileMode,
    val name: String,
    val oid: Oid
) : Comparable<TreeEntry> {
    init {
        require(name.isNotEmpty()) { "Tree entry name cannot be empty" }
        require('\u0000' !in name) { "Tree entry name cannot contain null byte" }
        require('/' !in name) { "Tree entry name cannot contain slash" }
    }

    override fun compareTo(other: TreeEntry): Int {
        val thisCompareName = if (mode.isDirectory) "$name/" else name
        val otherCompareName = if (other.mode.isDirectory) "${other.name}/" else other.name
        return thisCompareName.compareTo(otherCompareName)
    }

    fun serialize(): ByteArray {
        val modeBytes = mode.octal.toByteArray()
        val nameBytes = name.toByteArray()
        val oidBytes = oid.sha.chunked(2)
            .map { it.toInt(16).toByte() }
            .toByteArray()

        return modeBytes + " ".toByteArray() + nameBytes + byteArrayOf(0) + oidBytes
    }
}

enum class FileMode(val octal: String, val isDirectory: Boolean = false) {
    REGULAR_FILE("100644"),
    EXECUTABLE_FILE("100755"),
    SYMBOLIC_LINK("120000"),
    DIRECTORY("40000", isDirectory = true);

    companion object {
        fun from(octal: String): FileMode? = entries.find { it.octal == octal }
    }
}

data class Tree(
    val entries: List<TreeEntry>
) : GitObject {
    override val type: ObjectType = ObjectType.Tree
    override val oid: Oid by lazy {
        Oid.compute(serialize())
    }

    init {
        val sorted = entries.sorted()
        require(entries == sorted) {
            "Tree entries must be sorted"
        }
        require(entries.map { it.name }.distinct().size == entries.size) {
            "Tree entries must have unique names"
        }
    }

    override fun serialize(): ByteArray {
        val contentBytes = entries.flatMap { it.serialize().toList() }.toByteArray()
        val header = "tree ${contentBytes.size}\u0000".toByteArray()
        return header + contentBytes
    }

    companion object {
        fun empty(): Tree = Tree(emptyList())

        fun from(vararg entries: TreeEntry): Tree {
            return Tree(entries.toList().sorted())
        }

        fun from(entries: List<TreeEntry>): Tree {
            return Tree(entries.sorted())
        }
    }
}
