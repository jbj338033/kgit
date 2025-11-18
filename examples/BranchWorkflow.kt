package examples

import kr.jmo.kgit.api.Git
import kr.jmo.kgit.core.objects.GitSignature
import java.nio.file.Path
import kotlin.io.path.writeText

fun main() {
    val repoPath = Path.of("branch-example")
    val repo = Git.init(repoPath).getOrThrow()
    val author = GitSignature("Jane Dev", "jane@example.com")

    println("=== Feature Branch Workflow ===\n")

    repoPath.resolve("base.txt").writeText("Initial content")
    repo.commitAll("Initial commit", author)
    println("✓ Created initial commit on main")

    repo.createBranch("develop")
    println("✓ Created develop branch")

    repo.createBranch("feature/user-auth")
    repo.checkout("feature/user-auth")
    println("✓ Created and checked out feature/user-auth\n")

    repoPath.resolve("auth.kt").writeText("""
        class UserAuth {
            fun login(user: String, pass: String): Boolean {
                return true
            }
        }
    """.trimIndent())
    repo.add("*.kt")
    repo.commit("Add user authentication", author)
    println("✓ Committed authentication feature\n")

    repo.checkout("main")
    println("✓ Switched back to main\n")

    println("=== Branch Status ===")
    repo.listBranches().forEach { branch ->
        val marker = if (branch.isCurrent) "*" else " "
        val oid = branch.oid?.sha?.take(7) ?: "no commits"
        println("$marker ${branch.name.padEnd(25)} ($oid)")
    }

    println("\n=== Current State ===")
    println("Branch: ${repo.head.branch?.shortName}")
    println("Clean: ${repo.isClean}")
    println("HEAD: ${repo.head.oid?.sha?.take(7)}")
}
