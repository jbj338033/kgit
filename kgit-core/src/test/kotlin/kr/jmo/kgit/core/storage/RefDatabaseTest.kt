package kr.jmo.kgit.core.storage

import kr.jmo.kgit.core.Oid
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.*
import kotlin.test.*

class RefDatabaseTest {
    private lateinit var tempDir: Path
    private lateinit var gitDir: GitDirectory
    private lateinit var refDb: RefDatabase

    @BeforeTest
    fun setup() {
        tempDir = Files.createTempDirectory("kgit-test")
        gitDir = GitDirectory(tempDir)
        gitDir.initialize()
        refDb = RefDatabase(gitDir)
    }

    @AfterTest
    fun cleanup() {
        tempDir.toFile().deleteRecursively()
    }

    @Test
    fun `create branch`() {
        val oid = Oid("a".repeat(40))
        val result = refDb.createBranch("main", oid)

        assertTrue(result.isSuccess)
        val refName = result.getOrThrow()
        assertEquals("refs/heads/main", refName.fullName)
    }

    @Test
    fun `create branch creates file`() {
        val oid = Oid("b".repeat(40))
        refDb.createBranch("feature", oid)

        val refPath = gitDir.headsDir.resolve("feature")
        assertTrue(refPath.exists())
        assertEquals("${oid.sha}\n", refPath.readText())
    }

    @Test
    fun `cannot create duplicate branch`() {
        val oid = Oid("c".repeat(40))
        refDb.createBranch("duplicate", oid)

        val result = refDb.createBranch("duplicate", oid)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is RefAlreadyExistsException)
    }

    @Test
    fun `update branch`() {
        val oldOid = Oid("d".repeat(40))
        val newOid = Oid("e".repeat(40))

        refDb.createBranch("update-test", oldOid)
        val result = refDb.updateBranch("update-test", newOid)

        assertTrue(result.isSuccess)
        val resolved = refDb.resolve(RefName.branch("update-test")).getOrThrow()
        assertEquals(newOid, resolved)
    }

    @Test
    fun `cannot update non-existent branch`() {
        val oid = Oid("f".repeat(40))
        val result = refDb.updateBranch("non-existent", oid)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is RefNotFoundException)
    }

    @Test
    fun `delete branch`() {
        val oid = Oid("1".repeat(40))
        refDb.createBranch("to-delete", oid)

        val result = refDb.deleteBranch("to-delete")
        assertTrue(result.isSuccess)

        val refPath = gitDir.headsDir.resolve("to-delete")
        assertFalse(refPath.exists())
    }

    @Test
    fun `cannot delete non-existent branch`() {
        val result = refDb.deleteBranch("non-existent")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is RefNotFoundException)
    }

    @Test
    fun `create tag`() {
        val oid = Oid("2".repeat(40))
        val result = refDb.createTag("v1.0.0", oid)

        assertTrue(result.isSuccess)
        val refName = result.getOrThrow()
        assertEquals("refs/tags/v1.0.0", refName.fullName)
    }

    @Test
    fun `create tag creates file`() {
        val oid = Oid("3".repeat(40))
        refDb.createTag("v2.0.0", oid)

        val tagPath = gitDir.tagsDir.resolve("v2.0.0")
        assertTrue(tagPath.exists())
        assertEquals("${oid.sha}\n", tagPath.readText())
    }

    @Test
    fun `delete tag`() {
        val oid = Oid("4".repeat(40))
        refDb.createTag("delete-me", oid)

        val result = refDb.deleteTag("delete-me")
        assertTrue(result.isSuccess)

        val tagPath = gitDir.tagsDir.resolve("delete-me")
        assertFalse(tagPath.exists())
    }

    @Test
    fun `resolve branch ref`() {
        val oid = Oid("5".repeat(40))
        refDb.createBranch("resolve-test", oid)

        val resolved = refDb.resolve(RefName.branch("resolve-test")).getOrThrow()
        assertEquals(oid, resolved)
    }

    @Test
    fun `resolve tag ref`() {
        val oid = Oid("6".repeat(40))
        refDb.createTag("v3.0.0", oid)

        val resolved = refDb.resolve(RefName.tag("v3.0.0")).getOrThrow()
        assertEquals(oid, resolved)
    }

    @Test
    fun `resolve non-existent ref fails`() {
        val result = refDb.resolve(RefName.branch("does-not-exist"))
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is RefNotFoundException)
    }

    @Test
    fun `list branches`() {
        refDb.createBranch("main", Oid("a".repeat(40)))
        refDb.createBranch("develop", Oid("b".repeat(40)))
        refDb.createBranch("feature", Oid("c".repeat(40)))

        val branches = refDb.listBranches()
        assertEquals(3, branches.size)
        assertTrue(branches.any { it.shortName == "main" })
        assertTrue(branches.any { it.shortName == "develop" })
        assertTrue(branches.any { it.shortName == "feature" })
    }

    @Test
    fun `list tags`() {
        refDb.createTag("v1.0.0", Oid("d".repeat(40)))
        refDb.createTag("v2.0.0", Oid("e".repeat(40)))

        val tags = refDb.listTags()
        assertEquals(2, tags.size)
        assertTrue(tags.any { it.shortName == "v1.0.0" })
        assertTrue(tags.any { it.shortName == "v2.0.0" })
    }

    @Test
    fun `list branches when empty`() {
        val branches = refDb.listBranches()
        assertTrue(branches.isEmpty())
    }

    @Test
    fun `list tags when empty`() {
        val tags = refDb.listTags()
        assertTrue(tags.isEmpty())
    }
}
