package kr.jmo.kgit.api

import kr.jmo.kgit.core.storage.*
import java.nio.file.Path
import kotlin.io.path.*

object Git {
    fun init(path: Path): Result<Repository> = runCatching {
        val absolutePath = path.toAbsolutePath()

        if (!absolutePath.exists()) {
            absolutePath.createDirectories()
        }

        val gitDir = GitDirectory(absolutePath)

        if (gitDir.exists()) {
            throw RepositoryAlreadyExistsException(absolutePath)
        }

        gitDir.initialize()

        createRepository(absolutePath, gitDir)
    }

    fun open(path: Path): Result<Repository> = runCatching {
        val absolutePath = path.toAbsolutePath()

        if (!absolutePath.exists()) {
            throw RepositoryNotFoundException(absolutePath)
        }

        val gitDir = GitDirectory.findGitDirectory(absolutePath)
            ?: throw NotARepositoryException(absolutePath)

        if (!gitDir.isValid()) {
            throw InvalidRepositoryException(gitDir.root)
        }

        createRepository(gitDir.root, gitDir)
    }

    private fun createRepository(workDir: Path, gitDir: GitDirectory): Repository {
        val objectDb = ObjectDatabase(gitDir)
        val refDb = RefDatabase(gitDir)
        val headManager = HeadManager(gitDir)
        val index = Index(gitDir)

        return Repository(workDir, gitDir, objectDb, refDb, headManager, index)
    }
}

class RepositoryAlreadyExistsException(val path: Path) :
    Exception("Repository already exists at ${path.absolutePathString()}")

class RepositoryNotFoundException(val path: Path) :
    Exception("Repository not found at ${path.absolutePathString()}")

class NotARepositoryException(val path: Path) :
    Exception("Not a git repository: ${path.absolutePathString()}")

class InvalidRepositoryException(val path: Path) :
    Exception("Invalid git repository at ${path.absolutePathString()}")
