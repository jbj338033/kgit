package kr.jmo.kgit.api.operations

import kr.jmo.kgit.api.Repository
import kr.jmo.kgit.core.objects.Blob
import kr.jmo.kgit.core.objects.FileMode
import kr.jmo.kgit.core.storage.IndexEntry
import java.nio.file.FileSystems
import java.nio.file.Path
import kotlin.io.path.*

class AddOperation(private val repository: Repository) {

    fun add(pathspec: String): Result<Unit> = runCatching {
        val matchedFiles = findMatchingFiles(pathspec)

        if (matchedFiles.isEmpty()) {
            throw NoMatchingFilesException(pathspec)
        }

        matchedFiles.forEach { file ->
            addFile(file)
        }

        repository.index.write().getOrThrow()
    }

    fun addAll(): Result<Unit> = runCatching {
        val allFiles = repository.workDir.walk()
            .filter { it.isRegularFile() }
            .filter { !isInGitDir(it) }
            .toList()

        allFiles.forEach { file ->
            addFile(file)
        }

        repository.index.write().getOrThrow()
    }

    private fun addFile(file: Path) {
        val content = file.readBytes()
        val blob = Blob.from(content)
        val oid = repository.objectDb.write(blob)

        val relativePath = repository.workDir.relativize(file).toString()
        val mode = if (file.isExecutable()) FileMode.EXECUTABLE_FILE else FileMode.REGULAR_FILE
        val attrs = file.getLastModifiedTime()

        val entry = IndexEntry(
            mode = mode,
            oid = oid,
            path = relativePath,
            fileSize = content.size.toLong(),
            mtime = attrs
        )

        repository.index.add(entry)
    }

    private fun findMatchingFiles(pathspec: String): List<Path> {
        if (!pathspec.contains('*') && !pathspec.contains('?')) {
            val directPath = repository.workDir.resolve(pathspec)
            return if (directPath.exists() && directPath.isRegularFile()) {
                listOf(directPath)
            } else {
                emptyList()
            }
        }

        val matcher = FileSystems.getDefault().getPathMatcher("glob:$pathspec")

        return repository.workDir.walk()
            .filter { it.isRegularFile() }
            .filter { !isInGitDir(it) }
            .filter { file ->
                val relativePath = repository.workDir.relativize(file)
                matcher.matches(relativePath)
            }
            .toList()
    }

    private fun isInGitDir(path: Path): Boolean {
        return path.startsWith(repository.gitDir.gitDir)
    }
}

class NoMatchingFilesException(val pathspec: String) :
    Exception("No files matched pathspec: $pathspec")
