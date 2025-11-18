package kr.jmo.kgit.api

import kr.jmo.kgit.api.operations.AddOperation
import kr.jmo.kgit.api.operations.BranchInfo
import kr.jmo.kgit.api.operations.BranchOperation
import kr.jmo.kgit.api.operations.CommitOperation
import kr.jmo.kgit.core.Oid
import kr.jmo.kgit.core.objects.Commit
import kr.jmo.kgit.core.objects.GitSignature
import kr.jmo.kgit.core.storage.*
import java.nio.file.Path
import kotlin.io.path.*

class Repository internal constructor(
    val workDir: Path,
    internal val gitDir: GitDirectory,
    internal val objectDb: ObjectDatabase,
    internal val refDb: RefDatabase,
    internal val headManager: HeadManager,
    internal val index: Index
) {
    val isClean: Boolean
        get() {
            return !hasUnstagedChanges() && !hasStagedChanges()
        }

    val head: RepositoryHead
        get() = RepositoryHead(this)

    fun add(pathspec: String): Result<Unit> {
        return AddOperation(this).add(pathspec)
    }

    fun addAll(): Result<Unit> {
        return AddOperation(this).addAll()
    }

    fun commit(message: String, author: GitSignature? = null): Result<Commit> {
        return CommitOperation(this).commit(message, author)
    }

    fun commitAll(message: String, author: GitSignature? = null): Result<Commit> {
        return CommitOperation(this).commitAll(message, author)
    }

    fun createBranch(name: String, startPoint: Oid? = null): Result<RefName> {
        return BranchOperation(this).createBranch(name, startPoint)
    }

    fun deleteBranch(name: String, force: Boolean = false): Result<Unit> {
        return BranchOperation(this).deleteBranch(name, force)
    }

    fun renameBranch(oldName: String, newName: String): Result<RefName> {
        return BranchOperation(this).renameBranch(oldName, newName)
    }

    fun listBranches(): List<BranchInfo> {
        return BranchOperation(this).listBranches()
    }

    fun checkout(branch: String): Result<Unit> {
        return BranchOperation(this).checkout(branch)
    }

    private fun hasUnstagedChanges(): Boolean {
        return false
    }

    private fun hasStagedChanges(): Boolean {
        return index.size() > 0
    }
}

class RepositoryHead internal constructor(
    private val repository: Repository
) {
    val oid: Oid?
        get() = repository.headManager.resolve(repository.refDb).getOrNull()

    val branch: BranchRef?
        get() = repository.headManager.currentBranch().getOrNull()?.let {
            BranchRef(it, repository)
        }

    val isDetached: Boolean
        get() = repository.headManager.isDetached()
}

class BranchRef internal constructor(
    val name: RefName,
    private val repository: Repository
) {
    val shortName: String get() = name.shortName
    val fullName: String get() = name.fullName

    fun oid(): Oid? = repository.refDb.resolve(name).getOrNull()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BranchRef) return false
        return name == other.name
    }

    override fun hashCode(): Int = name.hashCode()

    override fun toString(): String = "BranchRef(name=$name)"
}
