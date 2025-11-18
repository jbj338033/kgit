package kr.jmo.kgit.core.storage

import kr.jmo.kgit.core.Oid
import java.nio.file.Path
import kotlin.io.path.*

class RefDatabase(private val gitDir: GitDirectory) {

    fun createBranch(name: String, oid: Oid): Result<RefName> = runCatching {
        val refName = RefName.branch(name)
        val refPath = gitDir.refsDir.resolve(refName.fullName.removePrefix("refs/"))

        if (refPath.exists()) {
            throw RefAlreadyExistsException(refName)
        }

        writeRef(refPath, oid)
        refName
    }

    fun updateBranch(name: String, oid: Oid): Result<RefName> = runCatching {
        val refName = RefName.branch(name)
        val refPath = gitDir.refsDir.resolve(refName.fullName.removePrefix("refs/"))

        if (!refPath.exists()) {
            throw RefNotFoundException(refName)
        }

        writeRef(refPath, oid)
        refName
    }

    fun deleteBranch(name: String): Result<Unit> = runCatching {
        val refName = RefName.branch(name)
        val refPath = gitDir.refsDir.resolve(refName.fullName.removePrefix("refs/"))

        if (!refPath.exists()) {
            throw RefNotFoundException(refName)
        }

        refPath.deleteExisting()
    }

    fun createTag(name: String, oid: Oid): Result<RefName> = runCatching {
        val refName = RefName.tag(name)
        val refPath = gitDir.refsDir.resolve(refName.fullName.removePrefix("refs/"))

        if (refPath.exists()) {
            throw RefAlreadyExistsException(refName)
        }

        writeRef(refPath, oid)
        refName
    }

    fun deleteTag(name: String): Result<Unit> = runCatching {
        val refName = RefName.tag(name)
        val refPath = gitDir.refsDir.resolve(refName.fullName.removePrefix("refs/"))

        if (!refPath.exists()) {
            throw RefNotFoundException(refName)
        }

        refPath.deleteExisting()
    }

    fun resolve(refName: RefName): Result<Oid> = runCatching {
        val refPath = gitDir.refsDir.resolve(refName.fullName.removePrefix("refs/"))

        if (!refPath.exists()) {
            throw RefNotFoundException(refName)
        }

        val content = refPath.readText().trim()
        parseRefContent(content, refName)
    }

    fun listBranches(): List<RefName> {
        val headsDir = gitDir.headsDir
        if (!headsDir.exists()) return emptyList()

        return headsDir.walk()
            .filter { it.isRegularFile() }
            .map { file ->
                val relativePath = headsDir.relativize(file).toString()
                RefName.branch(relativePath)
            }
            .toList()
    }

    fun listTags(): List<RefName> {
        val tagsDir = gitDir.tagsDir
        if (!tagsDir.exists()) return emptyList()

        return tagsDir.walk()
            .filter { it.isRegularFile() }
            .map { file ->
                val relativePath = tagsDir.relativize(file).toString()
                RefName.tag(relativePath)
            }
            .toList()
    }

    private fun writeRef(refPath: Path, oid: Oid) {
        refPath.parent?.createDirectories()
        refPath.writeText("${oid.sha}\n")
    }

    private fun parseRefContent(content: String, refName: RefName): Oid {
        if (content.startsWith("ref: ")) {
            val targetRefName = RefName(content.removePrefix("ref: "))
            return resolve(targetRefName).getOrThrow()
        }

        return try {
            Oid(content)
        } catch (e: IllegalArgumentException) {
            throw InvalidRefException(refName, "Invalid OID: $content")
        }
    }
}

class RefAlreadyExistsException(val refName: RefName) :
    Exception("Ref already exists: ${refName.fullName}")

class RefNotFoundException(val refName: RefName) :
    Exception("Ref not found: ${refName.fullName}")

class InvalidRefException(val refName: RefName, message: String) :
    Exception("Invalid ref ${refName.fullName}: $message")
