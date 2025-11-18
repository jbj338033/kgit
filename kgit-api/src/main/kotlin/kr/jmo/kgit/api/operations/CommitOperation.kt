package kr.jmo.kgit.api.operations

import kr.jmo.kgit.api.Repository
import kr.jmo.kgit.core.Oid
import kr.jmo.kgit.core.objects.*
import kr.jmo.kgit.core.storage.RefName
import kotlin.io.path.*

class CommitOperation(private val repository: Repository) {

    fun commit(message: String, author: GitSignature? = null): Result<Commit> = runCatching {
        if (repository.index.isEmpty()) {
            throw NothingToCommitException()
        }

        val actualAuthor = author ?: detectAuthor()
        val treeOid = writeTree()
        val parentOids = getParentCommits()

        val commit = Commit(
            tree = treeOid,
            parents = parentOids,
            author = actualAuthor,
            committer = actualAuthor,
            message = message
        )

        val commitOid = repository.objectDb.write(commit)

        updateCurrentBranch(commitOid)

        repository.index.clear()
        repository.index.write().getOrThrow()

        commit
    }

    fun commitAll(message: String, author: GitSignature? = null): Result<Commit> = runCatching {
        AddOperation(repository).addAll().getOrThrow()
        commit(message, author).getOrThrow()
    }

    private fun writeTree(): Oid {
        val entries = repository.index.listAll().map { indexEntry ->
            TreeEntry(
                mode = indexEntry.mode,
                name = indexEntry.path.substringAfterLast('/'),
                oid = indexEntry.oid
            )
        }

        if (entries.isEmpty()) {
            throw NothingToCommitException()
        }

        val tree = Tree.from(entries)
        return repository.objectDb.write(tree)
    }

    private fun getParentCommits(): List<Oid> {
        val currentOid = repository.head.oid ?: return emptyList()
        return listOf(currentOid)
    }

    private fun updateCurrentBranch(commitOid: Oid) {
        val currentBranch = repository.head.branch

        if (currentBranch != null) {
            val branchName = currentBranch.shortName
            if (repository.refDb.resolve(currentBranch.name).isSuccess) {
                repository.refDb.updateBranch(branchName, commitOid).getOrThrow()
            } else {
                repository.refDb.createBranch(branchName, commitOid).getOrThrow()
            }
        } else {
            repository.headManager.detach(commitOid).getOrThrow()
        }
    }

    private fun detectAuthor(): GitSignature {
        val name = detectAuthorName()
        val email = detectAuthorEmail()

        return GitSignature(name = name, email = email)
    }

    private fun detectAuthorName(): String {
        System.getenv("GIT_AUTHOR_NAME")?.let { return it }
        System.getenv("GIT_COMMITTER_NAME")?.let { return it }

        readGitConfig("user.name")?.let { return it }

        return System.getProperty("user.name") ?: "Unknown"
    }

    private fun detectAuthorEmail(): String {
        System.getenv("GIT_AUTHOR_EMAIL")?.let { return it }
        System.getenv("GIT_COMMITTER_EMAIL")?.let { return it }

        readGitConfig("user.email")?.let { return it }

        val username = System.getProperty("user.name") ?: "unknown"
        val hostname = try {
            java.net.InetAddress.getLocalHost().hostName
        } catch (e: Exception) {
            "localhost"
        }

        return "$username@$hostname"
    }

    private fun readGitConfig(key: String): String? {
        val configFile = repository.gitDir.configFile
        if (!configFile.exists()) return null

        val lines = configFile.readLines()
        var inUserSection = false

        for (line in lines) {
            val trimmed = line.trim()

            if (trimmed.startsWith("[user]")) {
                inUserSection = true
                continue
            }

            if (trimmed.startsWith("[") && !trimmed.startsWith("[user]")) {
                inUserSection = false
                continue
            }

            if (inUserSection && trimmed.contains("=")) {
                val parts = trimmed.split("=", limit = 2)
                val configKey = parts[0].trim()
                val configValue = parts.getOrNull(1)?.trim()

                if (configKey == key.substringAfter("user.") && configValue != null) {
                    return configValue
                }
            }
        }

        return null
    }
}

class NothingToCommitException : Exception("Nothing to commit, working tree clean")
