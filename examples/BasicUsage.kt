package examples

import kr.jmo.kgit.api.Git
import kr.jmo.kgit.core.objects.GitSignature
import java.nio.file.Path
import kotlin.io.path.writeText

fun main() {
    val repoPath = Path.of("example-repo")
    val repo = Git.init(repoPath).getOrThrow()

    val author = GitSignature("John Doe", "john@example.com")

    repoPath.resolve("README.md").writeText("# Example Repository")
    repoPath.resolve("src/Main.kt").apply {
        parent.toFile().mkdirs()
        writeText("""
            fun main() {
                println("Hello, kgit!")
            }
        """.trimIndent())
    }

    repo.addAll()
    val commit = repo.commit("Initial commit", author).getOrThrow()

    println("Repository initialized!")
    println("Commit: ${commit.oid.sha}")
    println("Author: ${commit.author.name} <${commit.author.email}>")
    println("Message: ${commit.message}")
}
