package kr.jmo.kgit.core.objects

import kr.jmo.kgit.core.Oid

data class Tag(
    val objectOid: Oid,
    val objectType: ObjectType,
    val tagName: String,
    val tagger: GitSignature,
    val message: String
) : GitObject {
    override val type: ObjectType = ObjectType.Tag
    override val oid: Oid by lazy {
        Oid.compute(serialize())
    }

    init {
        require(tagName.isNotBlank()) { "Tag name cannot be blank" }
        require('\n' !in tagName) { "Tag name cannot contain newlines" }
        require(message.isNotBlank()) { "Tag message cannot be blank" }
    }

    override fun serialize(): ByteArray {
        val content = buildString {
            append("object ${objectOid.sha}\n")
            append("type ${objectType.type}\n")
            append("tag $tagName\n")
            append("tagger ${tagger.format()}\n")
            append("\n")
            append(message)

            if (!message.endsWith('\n')) {
                append('\n')
            }
        }

        val contentBytes = content.toByteArray()
        val header = "tag ${contentBytes.size}\u0000".toByteArray()
        return header + contentBytes
    }

    companion object {
        fun create(
            objectOid: Oid,
            objectType: ObjectType,
            tagName: String,
            tagger: GitSignature,
            message: String
        ): Tag = Tag(objectOid, objectType, tagName, tagger, message)
    }
}
