package kr.jmo.kgit.core.storage

import kr.jmo.kgit.core.Oid
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.*
import kotlin.test.*

class HeadManagerTest {
    private lateinit var tempDir: Path
    private lateinit var gitDir: GitDirectory
    private lateinit var headManager: HeadManager
    private lateinit var refDb: RefDatabase

    @BeforeTest
    fun setup() {
        tempDir = Files.createTempDirectory("kgit-test")
        gitDir = GitDirectory(tempDir)
        gitDir.initialize()
        headManager = HeadManager(gitDir)
        refDb = RefDatabase(gitDir)
    }

    @AfterTest
    fun cleanup() {
        tempDir.toFile().deleteRecursively()
    }

    @Test
    fun `read HEAD after initialization`() {
        val result = headManager.read()
        assertTrue(result.isSuccess)

        val head = result.getOrThrow()
        assertTrue(head is HeadRef.Symbolic)
        assertEquals("refs/heads/main", (head as HeadRef.Symbolic).refName.fullName)
    }

    @Test
    fun `point to branch`() {
        headManager.pointToBranch("feature")

        val head = headManager.read().getOrThrow()
        assertTrue(head is HeadRef.Symbolic)
        assertEquals("refs/heads/feature", (head as HeadRef.Symbolic).refName.fullName)
    }

    @Test
    fun `detach HEAD`() {
        val oid = Oid("a".repeat(40))
        headManager.detach(oid)

        val head = headManager.read().getOrThrow()
        assertTrue(head is HeadRef.Detached)
        assertEquals(oid, (head as HeadRef.Detached).oid)
    }

    @Test
    fun `resolve symbolic HEAD`() {
        val oid = Oid("b".repeat(40))
        refDb.createBranch("main", oid)
        headManager.pointToBranch("main")

        val resolved = headManager.resolve(refDb).getOrThrow()
        assertEquals(oid, resolved)
    }

    @Test
    fun `resolve detached HEAD`() {
        val oid = Oid("c".repeat(40))
        headManager.detach(oid)

        val resolved = headManager.resolve(refDb).getOrThrow()
        assertEquals(oid, resolved)
    }

    @Test
    fun `current branch returns branch name when symbolic`() {
        headManager.pointToBranch("develop")

        val branch = headManager.currentBranch().getOrThrow()
        assertNotNull(branch)
        assertEquals("refs/heads/develop", branch.fullName)
        assertEquals("develop", branch.shortName)
    }

    @Test
    fun `current branch returns null when detached`() {
        val oid = Oid("d".repeat(40))
        headManager.detach(oid)

        val branch = headManager.currentBranch().getOrThrow()
        assertNull(branch)
    }

    @Test
    fun `isDetached returns false for symbolic HEAD`() {
        headManager.pointToBranch("main")
        assertFalse(headManager.isDetached())
    }

    @Test
    fun `isDetached returns true for detached HEAD`() {
        val oid = Oid("e".repeat(40))
        headManager.detach(oid)
        assertTrue(headManager.isDetached())
    }

    @Test
    fun `switch from symbolic to detached`() {
        headManager.pointToBranch("main")
        assertFalse(headManager.isDetached())

        val oid = Oid("f".repeat(40))
        headManager.detach(oid)
        assertTrue(headManager.isDetached())

        val head = headManager.read().getOrThrow()
        assertTrue(head is HeadRef.Detached)
        assertEquals(oid, (head as HeadRef.Detached).oid)
    }

    @Test
    fun `switch from detached to symbolic`() {
        val oid = Oid("1".repeat(40))
        headManager.detach(oid)
        assertTrue(headManager.isDetached())

        headManager.pointToBranch("feature")
        assertFalse(headManager.isDetached())

        val head = headManager.read().getOrThrow()
        assertTrue(head is HeadRef.Symbolic)
    }

    @Test
    fun `HEAD file contains correct format for symbolic ref`() {
        headManager.pointToBranch("my-branch")

        val content = gitDir.headFile.readText()
        assertEquals("ref: refs/heads/my-branch\n", content)
    }

    @Test
    fun `HEAD file contains correct format for detached ref`() {
        val oid = Oid("2".repeat(40))
        headManager.detach(oid)

        val content = gitDir.headFile.readText()
        assertEquals("${oid.sha}\n", content)
    }
}
