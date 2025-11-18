package kr.jmo.kgit.core.objects

import kr.jmo.kgit.core.Oid
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

data class GitSignature(
    val name: String,
    val email: String,
    val timestamp: Instant = Instant.now(),
    val timezoneOffset: Int = ZoneOffset.systemDefault().rules.getOffset(Instant.now()).totalSeconds
) {
    init {
        require(name.isNotBlank()) { "Name cannot be blank" }
        require(email.isNotBlank()) { "Email cannot be blank" }
        require('\n' !in name && '\n' !in email) { "Name and email cannot contain newlines" }
    }

    fun format(): String {
        val sign = if (timezoneOffset >= 0) "+" else "-"
        val absOffset = kotlin.math.abs(timezoneOffset)
        val hours = absOffset / 3600
        val minutes = (absOffset % 3600) / 60
        return "$name <$email> ${timestamp.epochSecond} $sign%02d%02d".format(hours, minutes)
    }
}

data class Commit(
    val tree: Oid,
    val parents: List<Oid> = emptyList(),
    val author: GitSignature,
    val committer: GitSignature = author,
    val message: String
) : GitObject {
    override val type: ObjectType = ObjectType.Commit
    override val oid: Oid by lazy {
        Oid.compute(serialize())
    }

    init {
        require(message.isNotBlank()) { "Commit message cannot be blank" }
    }

    override fun serialize(): ByteArray {
        val content = buildString {
            append("tree ${tree.sha}\n")

            parents.forEach { parent ->
                append("parent ${parent.sha}\n")
            }

            append("author ${author.format()}\n")
            append("committer ${committer.format()}\n")
            append("\n")
            append(message)

            if (!message.endsWith('\n')) {
                append('\n')
            }
        }

        val contentBytes = content.toByteArray()
        val header = "commit ${contentBytes.size}\u0000".toByteArray()
        return header + contentBytes
    }

    val isRoot: Boolean
        get() = parents.isEmpty()

    companion object {
        fun create(
            tree: Oid,
            parents: List<Oid> = emptyList(),
            author: GitSignature,
            committer: GitSignature = author,
            message: String
        ): Commit = Commit(tree, parents, author, committer, message)
    }
}
