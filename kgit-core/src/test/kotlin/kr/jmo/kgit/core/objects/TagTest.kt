package kr.jmo.kgit.core.objects

import kr.jmo.kgit.core.Oid
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class TagTest {
    private val testCommitOid = Oid("a".repeat(40))
    private val testTagger = GitSignature(
        name = "Tagger Name",
        email = "tagger@example.com",
        timestamp = Instant.ofEpochSecond(1234567890),
        timezoneOffset = 3600
    )

    @Test
    fun `create annotated tag for commit`() {
        val tag = Tag(
            objectOid = testCommitOid,
            objectType = ObjectType.Commit,
            tagName = "v1.0.0",
            tagger = testTagger,
            message = "Release version 1.0.0"
        )

        assertEquals(ObjectType.Tag, tag.type)
        assertEquals(testCommitOid, tag.objectOid)
        assertEquals(ObjectType.Commit, tag.objectType)
        assertEquals("v1.0.0", tag.tagName)
        assertEquals(testTagger, tag.tagger)
        assertEquals("Release version 1.0.0", tag.message)
    }

    @Test
    fun `create tag for different object types`() {
        val blobOid = Oid("b".repeat(40))
        val treeOid = Oid("c".repeat(40))

        val blobTag = Tag(
            objectOid = blobOid,
            objectType = ObjectType.Blob,
            tagName = "blob-tag",
            tagger = testTagger,
            message = "Tagging a blob"
        )

        val treeTag = Tag(
            objectOid = treeOid,
            objectType = ObjectType.Tree,
            tagName = "tree-tag",
            tagger = testTagger,
            message = "Tagging a tree"
        )

        assertEquals(ObjectType.Blob, blobTag.objectType)
        assertEquals(ObjectType.Tree, treeTag.objectType)
    }

    @Test
    fun `tag name validation`() {
        assertFailsWith<IllegalArgumentException> {
            Tag(
                objectOid = testCommitOid,
                objectType = ObjectType.Commit,
                tagName = "",
                tagger = testTagger,
                message = "Test"
            )
        }

        assertFailsWith<IllegalArgumentException> {
            Tag(
                objectOid = testCommitOid,
                objectType = ObjectType.Commit,
                tagName = "   ",
                tagger = testTagger,
                message = "Test"
            )
        }

        assertFailsWith<IllegalArgumentException> {
            Tag(
                objectOid = testCommitOid,
                objectType = ObjectType.Commit,
                tagName = "tag\nwith\nnewlines",
                tagger = testTagger,
                message = "Test"
            )
        }
    }

    @Test
    fun `tag message validation`() {
        assertFailsWith<IllegalArgumentException> {
            Tag(
                objectOid = testCommitOid,
                objectType = ObjectType.Commit,
                tagName = "v1.0.0",
                tagger = testTagger,
                message = ""
            )
        }

        assertFailsWith<IllegalArgumentException> {
            Tag(
                objectOid = testCommitOid,
                objectType = ObjectType.Commit,
                tagName = "v1.0.0",
                tagger = testTagger,
                message = "   "
            )
        }
    }

    @Test
    fun `tag serialization format`() {
        val tag = Tag(
            objectOid = testCommitOid,
            objectType = ObjectType.Commit,
            tagName = "v1.0.0",
            tagger = testTagger,
            message = "Release version 1.0.0"
        )

        val serialized = String(tag.serialize())

        assertTrue(serialized.startsWith("tag "))
        assertTrue(serialized.contains("object ${testCommitOid.sha}"))
        assertTrue(serialized.contains("type commit"))
        assertTrue(serialized.contains("tag v1.0.0"))
        assertTrue(serialized.contains("tagger ${testTagger.format()}"))
        assertTrue(serialized.contains("Release version 1.0.0"))
    }

    @Test
    fun `tag with multiline message`() {
        val multilineMessage = """
            Version 1.0.0

            This is a major release with the following changes:
            - Feature A
            - Feature B
            - Bug fixes
        """.trimIndent()

        val tag = Tag(
            objectOid = testCommitOid,
            objectType = ObjectType.Commit,
            tagName = "v1.0.0",
            tagger = testTagger,
            message = multilineMessage
        )

        assertEquals(multilineMessage, tag.message)

        val serialized = String(tag.serialize())
        assertTrue(serialized.contains(multilineMessage))
    }

    @Test
    fun `tag serialization adds trailing newline if missing`() {
        val tag = Tag(
            objectOid = testCommitOid,
            objectType = ObjectType.Commit,
            tagName = "v1.0.0",
            tagger = testTagger,
            message = "No trailing newline"
        )

        val serialized = String(tag.serialize())
        assertTrue(serialized.endsWith("No trailing newline\n"))
    }

    @Test
    fun `tag with existing trailing newline`() {
        val tag = Tag(
            objectOid = testCommitOid,
            objectType = ObjectType.Commit,
            tagName = "v1.0.0",
            tagger = testTagger,
            message = "Has trailing newline\n"
        )

        val serialized = String(tag.serialize())
        assertTrue(serialized.endsWith("Has trailing newline\n"))
        assertTrue(!serialized.endsWith("Has trailing newline\n\n"))
    }

    @Test
    fun `tag names can contain various characters`() {
        val validNames = listOf(
            "v1.0.0",
            "release-2023",
            "feature/new-api",
            "hotfix_1.2.3",
            "v1.0.0-rc.1"
        )

        validNames.forEach { name ->
            val tag = Tag(
                objectOid = testCommitOid,
                objectType = ObjectType.Commit,
                tagName = name,
                tagger = testTagger,
                message = "Test tag"
            )

            assertEquals(name, tag.tagName)
        }
    }
}
