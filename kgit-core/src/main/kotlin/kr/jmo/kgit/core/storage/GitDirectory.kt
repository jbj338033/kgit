package kr.jmo.kgit.core.storage

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.*

data class GitDirectory(val root: Path) {
    val gitDir: Path = root.resolve(".git")
    val objectsDir: Path = gitDir.resolve("objects")
    val refsDir: Path = gitDir.resolve("refs")
    val headsDir: Path = refsDir.resolve("heads")
    val tagsDir: Path = refsDir.resolve("tags")
    val headFile: Path = gitDir.resolve("HEAD")
    val configFile: Path = gitDir.resolve("config")
    val descriptionFile: Path = gitDir.resolve("description")
    val hooksDir: Path = gitDir.resolve("hooks")

    fun exists(): Boolean = gitDir.exists() && gitDir.isDirectory()

    fun isValid(): Boolean {
        if (!exists()) return false
        return objectsDir.exists() &&
               refsDir.exists() &&
               headsDir.exists() &&
               headFile.exists()
    }

    fun initialize() {
        require(!exists()) { "Git directory already exists at ${gitDir.absolutePathString()}" }

        gitDir.createDirectory()
        objectsDir.createDirectory()
        refsDir.createDirectory()
        headsDir.createDirectory()
        tagsDir.createDirectory()
        hooksDir.createDirectory()

        initializeHead()
        initializeConfig()
        initializeDescription()
        initializeObjectDirectories()
    }

    private fun initializeHead() {
        headFile.writeText("ref: refs/heads/main\n")
    }

    private fun initializeConfig() {
        val defaultConfig = """
            [core]
            	repositoryformatversion = 0
            	filemode = true
            	bare = false
            	logallrefupdates = true
        """.trimIndent()
        configFile.writeText(defaultConfig + "\n")
    }

    private fun initializeDescription() {
        descriptionFile.writeText("Unnamed repository; edit this file 'description' to name the repository.\n")
    }

    private fun initializeObjectDirectories() {
        for (i in 0..255) {
            val hex = "%02x".format(i)
            objectsDir.resolve(hex).createDirectory()
        }

        objectsDir.resolve("pack").createDirectory()
        objectsDir.resolve("info").createDirectory()
    }

    fun getObjectPath(oidPrefix: String): Path {
        require(oidPrefix.length >= 2) { "OID prefix must be at least 2 characters" }
        val dir = oidPrefix.substring(0, 2)
        val file = oidPrefix.substring(2)
        return objectsDir.resolve(dir).resolve(file)
    }

    companion object {
        fun findGitDirectory(startPath: Path): GitDirectory? {
            var current = startPath.toAbsolutePath()

            while (true) {
                val gitDir = GitDirectory(current)
                if (gitDir.exists()) {
                    return gitDir
                }

                current = current.parent ?: return null
            }
        }
    }
}
