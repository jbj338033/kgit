package kr.jmo.kgit.core.storage

import kotlin.io.path.*
import kotlin.test.*
import java.nio.file.Files
import java.nio.file.Path

class GitDirectoryTest {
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
    fun `git directory does not exist initially`() {
        val gitDir = GitDirectory(tempDir)
        assertFalse(gitDir.exists())
        assertFalse(gitDir.isValid())
    }

    @Test
    fun `initialize creates git directory structure`() {
        val gitDir = GitDirectory(tempDir)
        gitDir.initialize()

        assertTrue(gitDir.exists())
        assertTrue(gitDir.isValid())
        assertTrue(gitDir.gitDir.exists())
        assertTrue(gitDir.objectsDir.exists())
        assertTrue(gitDir.refsDir.exists())
        assertTrue(gitDir.headsDir.exists())
        assertTrue(gitDir.tagsDir.exists())
        assertTrue(gitDir.hooksDir.exists())
    }

    @Test
    fun `initialize creates HEAD file`() {
        val gitDir = GitDirectory(tempDir)
        gitDir.initialize()

        assertTrue(gitDir.headFile.exists())
        assertEquals("ref: refs/heads/main\n", gitDir.headFile.readText())
    }

    @Test
    fun `initialize creates config file`() {
        val gitDir = GitDirectory(tempDir)
        gitDir.initialize()

        assertTrue(gitDir.configFile.exists())
        val config = gitDir.configFile.readText()
        assertTrue(config.contains("[core]"))
        assertTrue(config.contains("repositoryformatversion = 0"))
    }

    @Test
    fun `initialize creates description file`() {
        val gitDir = GitDirectory(tempDir)
        gitDir.initialize()

        assertTrue(gitDir.descriptionFile.exists())
        assertTrue(gitDir.descriptionFile.readText().isNotEmpty())
    }

    @Test
    fun `initialize creates object subdirectories`() {
        val gitDir = GitDirectory(tempDir)
        gitDir.initialize()

        for (i in 0..255) {
            val hex = "%02x".format(i)
            val subDir = gitDir.objectsDir.resolve(hex)
            assertTrue(subDir.exists(), "Object subdirectory $hex should exist")
            assertTrue(subDir.isDirectory())
        }
    }

    @Test
    fun `initialize creates pack and info directories`() {
        val gitDir = GitDirectory(tempDir)
        gitDir.initialize()

        assertTrue(gitDir.objectsDir.resolve("pack").exists())
        assertTrue(gitDir.objectsDir.resolve("info").exists())
    }

    @Test
    fun `cannot initialize twice`() {
        val gitDir = GitDirectory(tempDir)
        gitDir.initialize()

        assertFailsWith<IllegalArgumentException> {
            gitDir.initialize()
        }
    }

    @Test
    fun `getObjectPath returns correct path`() {
        val gitDir = GitDirectory(tempDir)
        gitDir.initialize()

        val oid = "a".repeat(40)
        val path = gitDir.getObjectPath(oid)

        assertEquals(gitDir.objectsDir.resolve("aa").resolve("a".repeat(38)), path)
    }

    @Test
    fun `getObjectPath requires at least 2 characters`() {
        val gitDir = GitDirectory(tempDir)
        gitDir.initialize()

        assertFailsWith<IllegalArgumentException> {
            gitDir.getObjectPath("a")
        }
    }

    @Test
    fun `findGitDirectory finds git directory in current path`() {
        val gitDir = GitDirectory(tempDir)
        gitDir.initialize()

        val found = GitDirectory.findGitDirectory(tempDir)
        assertNotNull(found)
        assertEquals(tempDir, found.root)
    }

    @Test
    fun `findGitDirectory finds git directory in parent path`() {
        val gitDir = GitDirectory(tempDir)
        gitDir.initialize()

        val subDir = tempDir.resolve("sub").resolve("nested")
        subDir.createDirectories()

        val found = GitDirectory.findGitDirectory(subDir)
        assertNotNull(found)
        assertEquals(tempDir, found.root)
    }

    @Test
    fun `findGitDirectory returns null when not found`() {
        val found = GitDirectory.findGitDirectory(tempDir)
        assertNull(found)
    }
}
