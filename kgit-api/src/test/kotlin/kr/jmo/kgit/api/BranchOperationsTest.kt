package kr.jmo.kgit.api

import kr.jmo.kgit.core.objects.GitSignature
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.*
import kotlin.test.*

class BranchOperationsTest {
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

    private fun createCommit(message: String = "Test commit"): kr.jmo.kgit.core.objects.Commit {
        val file = tempDir.resolve("file-${System.currentTimeMillis()}.txt")
        file.writeText("content")
        repo.add(file.name)

        val author = GitSignature("Test", "test@example.com")
        return repo.commit(message, author).getOrThrow()
    }

    @Test
    fun `createBranch creates new branch`() {
        val commit = createCommit()

        val result = repo.createBranch("feature")
        assertTrue(result.isSuccess)

        val branchRef = result.getOrThrow()
        assertEquals("refs/heads/feature", branchRef.fullName)
    }

    @Test
    fun `createBranch from current HEAD`() {
        val commit = createCommit()

        repo.createBranch("feature")

        val featureOid = repo.refDb.resolve(kr.jmo.kgit.core.storage.RefName.branch("feature")).getOrThrow()
        assertEquals(commit.oid, featureOid)
    }

    @Test
    fun `createBranch from specific commit`() {
        val firstCommit = createCommit("First")
        val secondCommit = createCommit("Second")

        repo.createBranch("old-branch", firstCommit.oid)

        val branchOid = repo.refDb.resolve(kr.jmo.kgit.core.storage.RefName.branch("old-branch")).getOrThrow()
        assertEquals(firstCommit.oid, branchOid)
    }

    @Test
    fun `createBranch fails without commits`() {
        val result = repo.createBranch("feature")
        assertTrue(result.isFailure)
    }

    @Test
    fun `deleteBranch removes branch`() {
        createCommit()
        repo.createBranch("to-delete")

        val result = repo.deleteBranch("to-delete")
        assertTrue(result.isSuccess)

        val branches = repo.listBranches()
        assertFalse(branches.any { it.name == "to-delete" })
    }

    @Test
    fun `cannot delete current branch`() {
        createCommit()

        val result = repo.deleteBranch("main")
        assertTrue(result.isFailure)
    }

    @Test
    fun `renameBranch changes branch name`() {
        createCommit()
        repo.createBranch("old-name")

        val result = repo.renameBranch("old-name", "new-name")
        assertTrue(result.isSuccess)

        val branches = repo.listBranches()
        assertFalse(branches.any { it.name == "old-name" })
        assertTrue(branches.any { it.name == "new-name" })
    }

    @Test
    fun `renameBranch updates HEAD if current`() {
        createCommit()

        repo.renameBranch("main", "master")

        val currentBranch = repo.head.branch
        assertNotNull(currentBranch)
        assertEquals("master", currentBranch.shortName)
    }

    @Test
    fun `listBranches shows all branches`() {
        createCommit()
        repo.createBranch("feature1")
        repo.createBranch("feature2")
        repo.createBranch("develop")

        val branches = repo.listBranches()
        assertEquals(4, branches.size)

        val branchNames = branches.map { it.name }
        assertTrue(branchNames.contains("main"))
        assertTrue(branchNames.contains("feature1"))
        assertTrue(branchNames.contains("feature2"))
        assertTrue(branchNames.contains("develop"))
    }

    @Test
    fun `listBranches marks current branch`() {
        createCommit()
        repo.createBranch("feature")

        val branches = repo.listBranches()

        val mainBranch = branches.find { it.name == "main" }
        assertNotNull(mainBranch)
        assertTrue(mainBranch.isCurrent)

        val featureBranch = branches.find { it.name == "feature" }
        assertNotNull(featureBranch)
        assertFalse(featureBranch.isCurrent)
    }

    @Test
    fun `listBranches includes OIDs`() {
        val commit = createCommit()
        repo.createBranch("feature")

        val branches = repo.listBranches()

        branches.forEach { branch ->
            assertNotNull(branch.oid)
            assertEquals(commit.oid, branch.oid)
        }
    }

    @Test
    fun `checkout switches to existing branch`() {
        createCommit()
        repo.createBranch("feature")

        val result = repo.checkout("feature")
        assertTrue(result.isSuccess)

        val currentBranch = repo.head.branch
        assertNotNull(currentBranch)
        assertEquals("feature", currentBranch.shortName)
    }

    @Test
    fun `checkout fails for non-existent branch`() {
        createCommit()

        val result = repo.checkout("does-not-exist")
        assertTrue(result.isFailure)
    }

    @Test
    fun `checkout fails with uncommitted changes`() {
        createCommit()
        repo.createBranch("feature")

        val file = tempDir.resolve("uncommitted.txt")
        file.writeText("uncommitted")
        repo.add("uncommitted.txt")

        val result = repo.checkout("feature")
        assertTrue(result.isFailure)
    }

    @Test
    fun `checkout works with clean working directory`() {
        createCommit()
        repo.createBranch("feature")

        assertTrue(repo.isClean)

        val result = repo.checkout("feature")
        assertTrue(result.isSuccess)
    }

    @Test
    fun `multiple branch operations workflow`() {
        createCommit("Initial")

        repo.createBranch("develop")
        repo.checkout("develop")

        assertEquals("develop", repo.head.branch?.shortName)

        createCommit("Develop work")

        repo.checkout("main")
        assertEquals("main", repo.head.branch?.shortName)

        repo.createBranch("feature", startPoint = null)
        repo.checkout("feature")

        createCommit("Feature work")

        val branches = repo.listBranches()
        assertEquals(3, branches.size)
    }
}
