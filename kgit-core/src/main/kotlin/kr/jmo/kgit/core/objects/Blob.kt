package kr.jmo.kgit.core.objects

import kr.jmo.kgit.core.Oid

data class Blob(
    val content: ByteArray
) : GitObject {
    override val type: ObjectType = ObjectType.Blob
    override val oid: Oid by lazy {
        Oid.compute(serialize())
    }

    override fun serialize(): ByteArray {
        val header = "blob ${content.size}\u0000".toByteArray()
        return header + content
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Blob) return false
        return content.contentEquals(other.content)
    }

    override fun hashCode(): Int {
        return content.contentHashCode()
    }

    companion object {
        fun from(content: ByteArray): Blob = Blob(content)

        fun from(text: String): Blob = Blob(text.toByteArray())
    }
}
