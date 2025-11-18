package kr.jmo.kgit.core.objects

import kr.jmo.kgit.core.Oid
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CommitTest {
    private val testTreeOid = Oid("a".repeat(40))
    private val testParentOid = Oid("b".repeat(40))
    private val testAuthor = GitSignature(
        name = "Test Author",
        email = "test@example.com",
        timestamp = Instant.ofEpochSecond(1234567890),
        timezoneOffset = 3600
    )

    @Test
    fun `create simple commit`() {
        val commit = Commit(
            tree = testTreeOid,
            author = testAuthor,
            message = "Initial commit"
        )

        assertEquals(ObjectType.Commit, commit.type)
        assertEquals(testTreeOid, commit.tree)
        assertEquals(testAuthor, commit.author)
        assertEquals(testAuthor, commit.committer)
        assertEquals("Initial commit", commit.message)
        assertTrue(commit.isRoot)
    }

    @Test
    fun `create commit with parent`() {
        val commit = Commit(
            tree = testTreeOid,
            parents = listOf(testParentOid),
            author = testAuthor,
            message = "Second commit"
        )

        assertEquals(1, commit.parents.size)
        assertEquals(testParentOid, commit.parents[0])
        assertTrue(!commit.isRoot)
    }

    @Test
    fun `create merge commit with multiple parents`() {
        val parent1 = Oid("c".repeat(40))
        val parent2 = Oid("d".repeat(40))

        val commit = Commit(
            tree = testTreeOid,
            parents = listOf(parent1, parent2),
            author = testAuthor,
            message = "Merge commit"
        )

        assertEquals(2, commit.parents.size)
        assertTrue(!commit.isRoot)
    }

    @Test
    fun `commit with different author and committer`() {
        val committer = GitSignature(
            name = "Committer Name",
            email = "committer@example.com",
            timestamp = Instant.ofEpochSecond(1234567900),
            timezoneOffset = 7200
        )

        val commit = Commit(
            tree = testTreeOid,
            author = testAuthor,
            committer = committer,
            message = "Committed by someone else"
        )

        assertEquals(testAuthor, commit.author)
        assertEquals(committer, commit.committer)
    }

    @Test
    fun `commit message validation`() {
        assertFailsWith<IllegalArgumentException> {
            Commit(
                tree = testTreeOid,
                author = testAuthor,
                message = ""
            )
        }

        assertFailsWith<IllegalArgumentException> {
            Commit(
                tree = testTreeOid,
                author = testAuthor,
                message = "   "
            )
        }
    }

    @Test
    fun `git signature validation`() {
        assertFailsWith<IllegalArgumentException> {
            GitSignature(name = "", email = "test@example.com")
        }

        assertFailsWith<IllegalArgumentException> {
            GitSignature(name = "Test", email = "")
        }

        assertFailsWith<IllegalArgumentException> {
            GitSignature(name = "Test\nNewline", email = "test@example.com")
        }

        assertFailsWith<IllegalArgumentException> {
            GitSignature(name = "Test", email = "test\n@example.com")
        }
    }

    @Test
    fun `git signature formatting`() {
        val sig = GitSignature(
            name = "John Doe",
            email = "john@example.com",
            timestamp = Instant.ofEpochSecond(1609459200),
            timezoneOffset = 3600
        )

        val formatted = sig.format()
        assertEquals("John Doe <john@example.com> 1609459200 +0100", formatted)
    }

    @Test
    fun `git signature with negative timezone`() {
        val sig = GitSignature(
            name = "Jane Doe",
            email = "jane@example.com",
            timestamp = Instant.ofEpochSecond(1609459200),
            timezoneOffset = -18000
        )

        val formatted = sig.format()
        assertEquals("Jane Doe <jane@example.com> 1609459200 -0500", formatted)
    }

    @Test
    fun `commit serialization format`() {
        val commit = Commit(
            tree = testTreeOid,
            parents = listOf(testParentOid),
            author = testAuthor,
            committer = testAuthor,
            message = "Test commit message"
        )

        val serialized = String(commit.serialize())

        assertTrue(serialized.startsWith("commit "))
        assertTrue(serialized.contains("tree ${testTreeOid.sha}"))
        assertTrue(serialized.contains("parent ${testParentOid.sha}"))
        assertTrue(serialized.contains("author ${testAuthor.format()}"))
        assertTrue(serialized.contains("committer ${testAuthor.format()}"))
        assertTrue(serialized.contains("Test commit message"))
    }

    @Test
    fun `commit message with multiple lines`() {
        val multilineMessage = """
            Short description

            Longer description with multiple
            paragraphs explaining the change
        """.trimIndent()

        val commit = Commit(
            tree = testTreeOid,
            author = testAuthor,
            message = multilineMessage
        )

        assertEquals(multilineMessage, commit.message)

        val serialized = String(commit.serialize())
        assertTrue(serialized.contains(multilineMessage))
    }

    @Test
    fun `commit serialization adds trailing newline if missing`() {
        val commit = Commit(
            tree = testTreeOid,
            author = testAuthor,
            message = "No trailing newline"
        )

        val serialized = String(commit.serialize())
        assertTrue(serialized.endsWith("No trailing newline\n"))
    }

    @Test
    fun `commit with existing trailing newline`() {
        val commit = Commit(
            tree = testTreeOid,
            author = testAuthor,
            message = "Has trailing newline\n"
        )

        val serialized = String(commit.serialize())
        assertTrue(serialized.endsWith("Has trailing newline\n"))
        assertTrue(!serialized.endsWith("Has trailing newline\n\n"))
    }
}
