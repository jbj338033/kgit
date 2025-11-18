package kr.jmo.kgit.api.operations

import kr.jmo.kgit.api.Repository
import kr.jmo.kgit.core.Oid
import kr.jmo.kgit.core.storage.RefName

class BranchOperation(private val repository: Repository) {

    fun createBranch(name: String, startPoint: Oid? = null): Result<RefName> = runCatching {
        val oid = startPoint ?: repository.head.oid
            ?: throw NoBranchStartPointException(name)

        repository.refDb.createBranch(name, oid).getOrThrow()
    }

    fun deleteBranch(name: String, force: Boolean = false): Result<Unit> = runCatching {
        val currentBranch = repository.head.branch

        if (currentBranch != null && currentBranch.shortName == name) {
            throw CannotDeleteCurrentBranchException(name)
        }

        repository.refDb.deleteBranch(name).getOrThrow()
    }

    fun renameBranch(oldName: String, newName: String): Result<RefName> = runCatching {
        val oldRef = RefName.branch(oldName)
        val oid = repository.refDb.resolve(oldRef).getOrThrow()

        repository.refDb.createBranch(newName, oid).getOrThrow()
        repository.refDb.deleteBranch(oldName).getOrThrow()

        val currentBranch = repository.head.branch
        if (currentBranch != null && currentBranch.shortName == oldName) {
            repository.headManager.pointToBranch(newName).getOrThrow()
        }

        RefName.branch(newName)
    }

    fun listBranches(): List<BranchInfo> {
        val currentBranch = repository.head.branch?.shortName

        return repository.refDb.listBranches().map { refName ->
            val oid = repository.refDb.resolve(refName).getOrNull()
            BranchInfo(
                name = refName.shortName,
                refName = refName,
                oid = oid,
                isCurrent = refName.shortName == currentBranch
            )
        }
    }

    fun checkout(branch: String): Result<Unit> = runCatching {
        val refName = RefName.branch(branch)

        if (!repository.refDb.resolve(refName).isSuccess) {
            throw BranchNotFoundException(branch)
        }

        if (!repository.isClean) {
            throw WorkingDirectoryNotCleanException()
        }

        repository.headManager.pointToBranch(branch).getOrThrow()
    }
}

data class BranchInfo(
    val name: String,
    val refName: RefName,
    val oid: Oid?,
    val isCurrent: Boolean
)

class NoBranchStartPointException(val branchName: String) :
    Exception("Cannot create branch '$branchName': no start point available (no commits yet)")

class CannotDeleteCurrentBranchException(val branchName: String) :
    Exception("Cannot delete branch '$branchName': it is currently checked out")

class BranchNotFoundException(val branchName: String) :
    Exception("Branch not found: $branchName")

class WorkingDirectoryNotCleanException :
    Exception("Working directory is not clean. Commit or stash changes before checkout.")
