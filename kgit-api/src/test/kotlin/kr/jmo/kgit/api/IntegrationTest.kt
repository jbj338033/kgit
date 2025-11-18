package kr.jmo.kgit.api

import kr.jmo.kgit.test.GitTestRepository
import kotlin.test.*

class IntegrationTest {

    @Test
    fun `complete workflow - init, add, commit, branch, merge simulation`() {
        GitTestRepository().use { test ->
            val commit1 = test.commitFile("README.md", "# My Project", "Initial commit")

            assertNotNull(test.repo.head.oid)
            assertEquals(commit1.oid, test.repo.head.oid)
            assertEquals("main", test.repo.head.branch?.shortName)

            test.createBranch("develop")
            test.checkout("develop")

            assertEquals("develop", test.repo.head.branch?.shortName)

            val commit2 = test.commitFile("src/main.kt", "fun main() {}", "Add main")

            assertEquals(commit2.oid, test.repo.head.oid)
            assertEquals(1, commit2.parents.size)
            assertEquals(commit1.oid, commit2.parents[0])
        }
    }

    @Test
    fun `multiple branches workflow`() {
        GitTestRepository().use { test ->
            val initial = test.commitFile("base.txt", "base")

            test.createBranch("feature1")
            test.createBranch("feature2")
            test.createBranch("hotfix")

            val branches = test.repo.listBranches()
            assertEquals(4, branches.size)

            assertTrue(branches.any { it.name == "main" && it.isCurrent })
            assertTrue(branches.any { it.name == "feature1" && !it.isCurrent })
            assertTrue(branches.any { it.name == "feature2" && !it.isCurrent })
            assertTrue(branches.any { it.name == "hotfix" && !it.isCurrent })

            branches.forEach { branch ->
                assertEquals(initial.oid, branch.oid)
            }
        }
    }

    @Test
    fun `feature branch workflow`() {
        GitTestRepository().use { test ->
            test.commitFile("README.md", "# Project")
            test.commitFile("LICENSE", "MIT")

            test.createBranch("feature/new-api")
            test.checkout("feature/new-api")

            test.commitFile("api.kt", "interface API {}")
            test.commitFile("impl.kt", "class Impl : API")

            val featureBranches = test.repo.listBranches()
                .filter { it.name.startsWith("feature/") }

            assertEquals(1, featureBranches.size)
            assertTrue(featureBranches[0].isCurrent)
        }
    }

    @Test
    fun `commit history chain`() {
        GitTestRepository().use { test ->
            val commit1 = test.commitFile("file1.txt", "1", "Commit 1")
            val commit2 = test.commitFile("file2.txt", "2", "Commit 2")
            val commit3 = test.commitFile("file3.txt", "3", "Commit 3")

            assertEquals(emptyList(), commit1.parents)
            assertEquals(listOf(commit1.oid), commit2.parents)
            assertEquals(listOf(commit2.oid), commit3.parents)

            assertEquals(commit3.oid, test.repo.head.oid)
        }
    }

    @Test
    fun `branch from specific commit`() {
        GitTestRepository().use { test ->
            val commit1 = test.commitFile("v1.txt", "version 1", "v1")
            val commit2 = test.commitFile("v2.txt", "version 2", "v2")
            val commit3 = test.commitFile("v3.txt", "version 3", "v3")

            test.createBranch("release-v1", commit1.oid)
            test.createBranch("release-v2", commit2.oid)

            val releasev1Oid = test.repo.refDb.resolve(
                kr.jmo.kgit.core.storage.RefName.branch("release-v1")
            ).getOrThrow()

            val releasev2Oid = test.repo.refDb.resolve(
                kr.jmo.kgit.core.storage.RefName.branch("release-v2")
            ).getOrThrow()

            assertEquals(commit1.oid, releasev1Oid)
            assertEquals(commit2.oid, releasev2Oid)
        }
    }

    @Test
    fun `rename branch workflow`() {
        GitTestRepository().use { test ->
            test.commitFile("init.txt", "init")

            test.repo.renameBranch("main", "master")

            assertEquals("master", test.repo.head.branch?.shortName)

            val branches = test.repo.listBranches()
            assertFalse(branches.any { it.name == "main" })
            assertTrue(branches.any { it.name == "master" && it.isCurrent })
        }
    }

    @Test
    fun `commit with multiple files`() {
        GitTestRepository().use { test ->
            val files = mapOf(
                "src/main.kt" to "fun main() {}",
                "src/util.kt" to "object Util",
                "test/test.kt" to "class Test",
                "README.md" to "# Project"
            )

            val commit = test.commitFiles(files, "Initial structure")

            assertEquals("Initial structure", commit.message)

            files.keys.forEach { filename ->
                assertTrue(test.fileExists(filename))
            }
        }
    }

    @Test
    fun `staged files are cleared after commit`() {
        GitTestRepository().use { test ->
            test.writeFile("file.txt", "content")
            test.repo.add("file.txt")

            assertEquals(1, test.repo.index.size())
            assertFalse(test.repo.isClean)

            test.repo.commit("Add file", test.defaultAuthor())

            assertEquals(0, test.repo.index.size())
            assertTrue(test.repo.isClean)
        }
    }

    @Test
    fun `cannot checkout with uncommitted changes`() {
        GitTestRepository().use { test ->
            test.commitFile("base.txt", "base")
            test.createBranch("other")

            test.writeFile("uncommitted.txt", "not committed")
            test.repo.add("uncommitted.txt")

            assertFalse(test.repo.isClean)

            val result = test.repo.checkout("other")
            assertTrue(result.isFailure)

            assertEquals("main", test.repo.head.branch?.shortName)
        }
    }

    @Test
    fun `delete non-current branch`() {
        GitTestRepository().use { test ->
            test.commitFile("base.txt", "base")
            test.createBranch("temp")

            assertEquals("main", test.repo.head.branch?.shortName)

            test.repo.deleteBranch("temp")

            val branches = test.repo.listBranches()
            assertFalse(branches.any { it.name == "temp" })
        }
    }

    @Test
    fun `repository state after operations`() {
        GitTestRepository().use { test ->
            assertTrue(test.repo.isClean)

            test.commitFile("file1.txt", "content1")
            assertTrue(test.repo.isClean)

            test.writeFile("file2.txt", "content2")
            test.repo.add("file2.txt")
            assertFalse(test.repo.isClean)

            test.repo.commit("Add file2", test.defaultAuthor())
            assertTrue(test.repo.isClean)
        }
    }

    @Test
    fun `commitAll convenience method`() {
        GitTestRepository().use { test ->
            test.writeFile("a.txt", "a")
            test.writeFile("b.txt", "b")
            test.writeFile("c.txt", "c")

            val commit = test.repo.commitAll("Add all", test.defaultAuthor()).getOrThrow()

            assertEquals("Add all", commit.message)
            assertTrue(test.repo.isClean)
            assertEquals(commit.oid, test.repo.head.oid)
        }
    }
}
