package kr.jmo.kgit.api

import kr.jmo.kgit.core.Oid
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.*
import kotlin.test.*

class RepositoryTest {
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
    fun `repository has work directory`() {
        assertEquals(tempDir, repo.workDir)
    }

    @Test
    fun `isClean returns true for new repository`() {
        assertTrue(repo.isClean)
    }

    @Test
    fun `head exists`() {
        assertNotNull(repo.head)
    }

    @Test
    fun `head points to main branch initially`() {
        val branch = repo.head.branch

        assertNotNull(branch)
        assertEquals("main", branch.shortName)
        assertEquals("refs/heads/main", branch.fullName)
    }

    @Test
    fun `head is symbolic initially`() {
        assertFalse(repo.head.isDetached)
    }

    @Test
    fun `head oid is null when branch has no commits`() {
        val oid = repo.head.oid
        assertNull(oid)
    }

    @Test
    fun `head oid returns commit after creating branch`() {
        val commitOid = Oid("a".repeat(40))
        repo.refDb.createBranch("main", commitOid)

        val oid = repo.head.oid
        assertEquals(commitOid, oid)
    }

    @Test
    fun `head becomes detached after detaching`() {
        val commitOid = Oid("b".repeat(40))
        repo.headManager.detach(commitOid)

        assertTrue(repo.head.isDetached)
        assertNull(repo.head.branch)
        assertEquals(commitOid, repo.head.oid)
    }

    @Test
    fun `head returns to symbolic after pointing to branch`() {
        val commitOid = Oid("c".repeat(40))
        repo.headManager.detach(commitOid)
        assertTrue(repo.head.isDetached)

        repo.headManager.pointToBranch("develop")
        assertFalse(repo.head.isDetached)

        val branch = repo.head.branch
        assertNotNull(branch)
        assertEquals("develop", branch.shortName)
    }

    @Test
    fun `branch ref returns oid`() {
        val commitOid = Oid("d".repeat(40))
        repo.refDb.createBranch("feature", commitOid)
        repo.headManager.pointToBranch("feature")

        val branch = repo.head.branch
        assertNotNull(branch)
        assertEquals(commitOid, branch.oid())
    }

    @Test
    fun `branch ref has short and full names`() {
        repo.headManager.pointToBranch("my-branch")

        val branch = repo.head.branch
        assertNotNull(branch)
        assertEquals("my-branch", branch.shortName)
        assertEquals("refs/heads/my-branch", branch.fullName)
    }

    @Test
    fun `repository properties are accessible`() {
        assertNotNull(repo.gitDir)
        assertNotNull(repo.objectDb)
        assertNotNull(repo.refDb)
        assertNotNull(repo.headManager)
    }
}
