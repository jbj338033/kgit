package kr.jmo.kgit.api

import kr.jmo.kgit.core.objects.GitSignature
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import kotlin.io.path.*
import kotlin.test.*

class AddCommitTest {
    private lateinit var tempDir: Path
    private lateinit var repo: Repository

    @BeforeTest
    fun setup() {
        tempDir = Files.createTempDirectory("kgit-test")
        repo = Git.init(tempDir).getOrThrow()
    }

    @AfterTest
    fun cleanup() {
        tempDir.toFile().deleteRecursively()
    }

    @Test
    fun `add single file`() {
        val file = tempDir.resolve("test.txt")
        file.writeText("hello world")

        val result = repo.add("test.txt")
        assertTrue(result.isSuccess)
        assertTrue(repo.index.contains("test.txt"))
    }

    @Test
    fun `add multiple files with glob`() {
        tempDir.resolve("file1.txt").writeText("content 1")
        tempDir.resolve("file2.txt").writeText("content 2")
        tempDir.resolve("file3.kt").writeText("content 3")

        val result = repo.add("*.txt")
        assertTrue(result.isSuccess)

        assertTrue(repo.index.contains("file1.txt"))
        assertTrue(repo.index.contains("file2.txt"))
        assertFalse(repo.index.contains("file3.kt"))
    }

    @Test
    fun `addAll adds all files`() {
        tempDir.resolve("file1.txt").writeText("content 1")
        tempDir.resolve("file2.kt").writeText("content 2")

        val subdir = tempDir.resolve("subdir")
        subdir.createDirectory()
        subdir.resolve("file3.java").writeText("content 3")

        val result = repo.addAll()
        assertTrue(result.isSuccess)

        assertEquals(3, repo.index.size())
        assertTrue(repo.index.contains("file1.txt"))
        assertTrue(repo.index.contains("file2.kt"))
        assertTrue(repo.index.contains("subdir/file3.java"))
    }

    @Test
    fun `add stores file content as blob`() {
        val file = tempDir.resolve("test.txt")
        val content = "test content"
        file.writeText(content)

        repo.add("test.txt")

        val entry = repo.index.get("test.txt")
        assertNotNull(entry)

        val blob = repo.objectDb.read(entry.oid).getOrThrow()
        assertTrue(blob is kr.jmo.kgit.core.objects.Blob)
        assertEquals(content, String((blob as kr.jmo.kgit.core.objects.Blob).content))
    }

    @Test
    fun `commit creates commit object`() {
        val file = tempDir.resolve("file.txt")
        file.writeText("content")

        repo.add("file.txt")

        val author = GitSignature(
            name = "Test Author",
            email = "test@example.com",
            timestamp = Instant.now()
        )

        val result = repo.commit("Initial commit", author)
        assertTrue(result.isSuccess)

        val commit = result.getOrThrow()
        assertEquals("Initial commit", commit.message)
        assertEquals(author.name, commit.author.name)
        assertEquals(author.email, commit.author.email)
    }

    @Test
    fun `commit updates HEAD`() {
        val file = tempDir.resolve("file.txt")
        file.writeText("content")

        repo.add("file.txt")

        val author = GitSignature("Test", "test@example.com")
        val commit = repo.commit("Test commit", author).getOrThrow()

        val headOid = repo.head.oid
        assertNotNull(headOid)
        assertEquals(commit.oid, headOid)
    }

    @Test
    fun `commit clears index`() {
        val file = tempDir.resolve("file.txt")
        file.writeText("content")

        repo.add("file.txt")
        assertEquals(1, repo.index.size())

        val author = GitSignature("Test", "test@example.com")
        repo.commit("Test commit", author)

        assertEquals(0, repo.index.size())
    }

    @Test
    fun `second commit has parent`() {
        val author = GitSignature("Test", "test@example.com")

        tempDir.resolve("file1.txt").writeText("first")
        repo.add("file1.txt")
        val firstCommit = repo.commit("First commit", author).getOrThrow()

        tempDir.resolve("file2.txt").writeText("second")
        repo.add("file2.txt")
        val secondCommit = repo.commit("Second commit", author).getOrThrow()

        assertEquals(1, secondCommit.parents.size)
        assertEquals(firstCommit.oid, secondCommit.parents[0])
    }

    @Test
    fun `commitAll adds and commits in one operation`() {
        tempDir.resolve("file1.txt").writeText("content 1")
        tempDir.resolve("file2.txt").writeText("content 2")

        val author = GitSignature("Test", "test@example.com")
        val result = repo.commitAll("Commit all", author)

        assertTrue(result.isSuccess)
        val commit = result.getOrThrow()
        assertEquals("Commit all", commit.message)

        val headOid = repo.head.oid
        assertEquals(commit.oid, headOid)
    }

    @Test
    fun `cannot commit without staging files`() {
        val author = GitSignature("Test", "test@example.com")
        val result = repo.commit("Empty commit", author)

        assertTrue(result.isFailure)
    }

    @Test
    fun `isClean returns false when files are staged`() {
        assertTrue(repo.isClean)

        val file = tempDir.resolve("file.txt")
        file.writeText("content")
        repo.add("file.txt")

        assertFalse(repo.isClean)
    }

    @Test
    fun `isClean returns true after commit`() {
        val file = tempDir.resolve("file.txt")
        file.writeText("content")
        repo.add("file.txt")

        assertFalse(repo.isClean)

        val author = GitSignature("Test", "test@example.com")
        repo.commit("Test", author)

        assertTrue(repo.isClean)
    }

    @Test
    fun `add executable file preserves mode`() {
        val file = tempDir.resolve("script.sh")
        file.writeText("#!/bin/bash\necho hello")
        file.toFile().setExecutable(true)

        repo.add("script.sh")

        val entry = repo.index.get("script.sh")
        assertNotNull(entry)
        assertEquals(kr.jmo.kgit.core.objects.FileMode.EXECUTABLE_FILE, entry.mode)
    }

    @Test
    fun `add non-executable file has regular mode`() {
        val file = tempDir.resolve("document.txt")
        file.writeText("content")

        repo.add("document.txt")

        val entry = repo.index.get("document.txt")
        assertNotNull(entry)
        assertEquals(kr.jmo.kgit.core.objects.FileMode.REGULAR_FILE, entry.mode)
    }
}
