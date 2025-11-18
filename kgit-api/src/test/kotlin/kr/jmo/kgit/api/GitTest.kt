package kr.jmo.kgit.api

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.*
import kotlin.test.*

class GitTest {
    private lateinit var tempDir: Path

    @BeforeTest
    fun setup() {
        tempDir = Files.createTempDirectory("kgit-test")
    }

    @AfterTest
    fun cleanup() {
        tempDir.toFile().deleteRecursively()
    }

    @Test
    fun `init creates new repository`() {
        val result = Git.init(tempDir)

        assertTrue(result.isSuccess)
        val repo = result.getOrThrow()
        assertEquals(tempDir, repo.workDir)
        assertTrue(repo.gitDir.exists())
        assertTrue(repo.gitDir.isValid())
    }

    @Test
    fun `init creates git directory structure`() {
        Git.init(tempDir)

        val gitDir = tempDir.resolve(".git")
        assertTrue(gitDir.exists())
        assertTrue(gitDir.resolve("objects").exists())
        assertTrue(gitDir.resolve("refs").exists())
        assertTrue(gitDir.resolve("refs/heads").exists())
        assertTrue(gitDir.resolve("refs/tags").exists())
        assertTrue(gitDir.resolve("HEAD").exists())
    }

    @Test
    fun `init creates directory if it does not exist`() {
        val newDir = tempDir.resolve("new-repo")
        assertFalse(newDir.exists())

        val result = Git.init(newDir)

        assertTrue(result.isSuccess)
        assertTrue(newDir.exists())
        assertTrue(newDir.resolve(".git").exists())
    }

    @Test
    fun `init fails if repository already exists`() {
        Git.init(tempDir)

        val result = Git.init(tempDir)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is RepositoryAlreadyExistsException)
    }

    @Test
    fun `open existing repository`() {
        Git.init(tempDir)

        val result = Git.open(tempDir)

        assertTrue(result.isSuccess)
        val repo = result.getOrThrow()
        assertEquals(tempDir, repo.workDir)
    }

    @Test
    fun `open from subdirectory`() {
        Git.init(tempDir)

        val subDir = tempDir.resolve("sub/nested/deep")
        subDir.createDirectories()

        val result = Git.open(subDir)

        assertTrue(result.isSuccess)
        val repo = result.getOrThrow()
        assertEquals(tempDir, repo.workDir)
    }

    @Test
    fun `open fails if directory does not exist`() {
        val nonExistent = tempDir.resolve("does-not-exist")

        val result = Git.open(nonExistent)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is RepositoryNotFoundException)
    }

    @Test
    fun `open fails if not a git repository`() {
        val result = Git.open(tempDir)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is NotARepositoryException)
    }

    @Test
    fun `init then reopen repository works correctly`() {
        val initResult = Git.init(tempDir)
        assertTrue(initResult.isSuccess)

        val openResult = Git.open(tempDir)
        assertTrue(openResult.isSuccess)

        val repo = openResult.getOrThrow()
        assertTrue(repo.gitDir.isValid())
    }
}
