package kr.jmo.kgit.test

import kr.jmo.kgit.api.Git
import kr.jmo.kgit.api.Repository
import kr.jmo.kgit.core.Oid
import kr.jmo.kgit.core.objects.Commit
import kr.jmo.kgit.core.objects.GitSignature
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import kotlin.io.path.*

class GitTestRepository : AutoCloseable {
    val tempDir: Path = Files.createTempDirectory("kgit-test")
    val repo: Repository = Git.init(tempDir).getOrThrow()

    fun commitFile(
        name: String,
        content: String,
        message: String = "Add $name",
        author: GitSignature = defaultAuthor()
    ): Commit {
        val file = tempDir.resolve(name)
        file.parent?.createDirectories()
        file.writeText(content)

        repo.add(name).getOrThrow()
        return repo.commit(message, author).getOrThrow()
    }

    fun commitFiles(
        files: Map<String, String>,
        message: String = "Add files",
        author: GitSignature = defaultAuthor()
    ): Commit {
        files.forEach { (name, content) ->
            val file = tempDir.resolve(name)
            file.parent?.createDirectories()
            file.writeText(content)
        }

        repo.addAll().getOrThrow()
        return repo.commit(message, author).getOrThrow()
    }

    fun createBranch(name: String, startPoint: Oid? = null) {
        repo.createBranch(name, startPoint).getOrThrow()
    }

    fun checkout(branch: String) {
        repo.checkout(branch).getOrThrow()
    }

    fun writeFile(name: String, content: String): Path {
        val file = tempDir.resolve(name)
        file.parent?.createDirectories()
        file.writeText(content)
        return file
    }

    fun readFile(name: String): String {
        return tempDir.resolve(name).readText()
    }

    fun fileExists(name: String): Boolean {
        return tempDir.resolve(name).exists()
    }

    fun defaultAuthor(): GitSignature {
        return GitSignature(
            name = "Test Author",
            email = "test@example.com",
            timestamp = Instant.ofEpochSecond(1234567890)
        )
    }

    override fun close() {
        tempDir.toFile().deleteRecursively()
    }
}
