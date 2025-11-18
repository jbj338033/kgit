package kr.jmo.kgit.core.storage

import kr.jmo.kgit.core.Oid
import kotlin.io.path.*

sealed class HeadRef {
    data class Symbolic(val refName: RefName) : HeadRef()
    data class Detached(val oid: Oid) : HeadRef()
}

class HeadManager(private val gitDir: GitDirectory) {

    fun read(): Result<HeadRef> = runCatching {
        if (!gitDir.headFile.exists()) {
            throw HeadNotFoundException()
        }

        val content = gitDir.headFile.readText().trim()
        parseHead(content)
    }

    fun pointToBranch(branchName: String): Result<Unit> = runCatching {
        val refName = RefName.branch(branchName)
        gitDir.headFile.writeText("ref: ${refName.fullName}\n")
    }

    fun detach(oid: Oid): Result<Unit> = runCatching {
        gitDir.headFile.writeText("${oid.sha}\n")
    }

    fun resolve(refDb: RefDatabase): Result<Oid> = runCatching {
        when (val head = read().getOrThrow()) {
            is HeadRef.Detached -> head.oid
            is HeadRef.Symbolic -> refDb.resolve(head.refName).getOrThrow()
        }
    }

    fun currentBranch(): Result<RefName?> = runCatching {
        when (val head = read().getOrThrow()) {
            is HeadRef.Symbolic -> head.refName
            is HeadRef.Detached -> null
        }
    }

    fun isDetached(): Boolean {
        return read().getOrNull() is HeadRef.Detached
    }

    private fun parseHead(content: String): HeadRef {
        return if (content.startsWith("ref: ")) {
            val refName = content.removePrefix("ref: ")
            HeadRef.Symbolic(RefName(refName))
        } else {
            try {
                val oid = Oid(content)
                HeadRef.Detached(oid)
            } catch (e: IllegalArgumentException) {
                throw InvalidHeadException("Invalid HEAD content: $content")
            }
        }
    }
}

class HeadNotFoundException : Exception("HEAD file not found")

class InvalidHeadException(message: String) : Exception(message)
