# kgit

**Git operations should feel native to Kotlin**

A type-safe, idiomatic Kotlin library for Git operations. kgit brings Kotlin's conciseness and safety to Git, replacing JGit's Java-era verbosity with a modern, intuitive API.

[![CI](https://github.com/jmoutte/kgit/workflows/CI/badge.svg)](https://github.com/jmoutte/kgit/actions)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)
[![Kotlin](https://img.shields.io/badge/kotlin-2.2.20-purple.svg)](https://kotlinlang.org/)
[![Maven Central](https://img.shields.io/maven-central/v/kr.jmo.kgit/kgit-api)](https://search.maven.org/search?q=kr.jmo.kgit)

## Features

✅ **Type-Safe**: Value classes (`Oid`, `RefName`) and sealed types for compile-time safety
✅ **Kotlin-First**: Idiomatic API with `Result`, extension functions, and DSL
✅ **Simple & Powerful**: Progressive disclosure - simple tasks stay simple
✅ **Well-Tested**: 159 comprehensive tests with 100% pass rate
✅ **Zero Dependencies**: Pure Kotlin with minimal external dependencies

## Quick Start

### Add Dependency

**Gradle (Kotlin DSL)**:
```kotlin
repositories {
    mavenCentral()
    // For SNAPSHOT versions:
    maven("https://s01.oss.sonatype.org/content/repositories/snapshots/")
}

dependencies {
    implementation("kr.jmo.kgit:kgit-api:0.1.0-SNAPSHOT")
}
```

**Maven**:
```xml
<repositories>
    <repository>
        <id>sonatype-snapshots</id>
        <url>https://s01.oss.sonatype.org/content/repositories/snapshots/</url>
        <snapshots><enabled>true</enabled></snapshots>
    </repository>
</repositories>

<dependency>
    <groupId>kr.jmo.kgit</groupId>
    <artifactId>kgit-api</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

### Basic Usage

```kotlin
import kr.jmo.kgit.api.Git
import kr.jmo.kgit.core.objects.GitSignature
import java.nio.file.Path

// Initialize repository
val repo = Git.init(Path.of("/path/to/repo")).getOrThrow()

// Configure author
val author = GitSignature("John Doe", "john@example.com")

// Add files and commit
repo.add("*.kt")
repo.commit("Add Kotlin files", author)

// Or do it in one step
repo.commitAll("Quick commit", author)

// Branch operations
repo.createBranch("develop")
repo.checkout("develop")

// List branches
repo.listBranches().forEach { branch ->
    val marker = if (branch.isCurrent) "*" else " "
    println("$marker ${branch.name}")
}

// Check status
println("Clean: ${repo.isClean}")
println("Current: ${repo.head.branch?.shortName}")
```

## Core Concepts

### Type Safety

kgit uses value classes and sealed types for maximum safety:

```kotlin
@JvmInline
value class Oid(val sha: String)  // Object IDs

@JvmInline
value class RefName(val fullName: String)  // Branch/tag names

sealed interface GitError {
    data class NotARepository(val path: Path) : GitError
    data class BranchNotFound(val branch: String) : GitError
    // ...
}
```

### Progressive Disclosure

Simple tasks use simple APIs, complex tasks expose more control:

```kotlin
// Simple
repo.commitAll("Quick fix")

// Advanced
repo.commit {
    message = "Detailed work"
    author = Author("John", "john@example.com")
    // More options available when needed
}
```

### Result-Based Error Handling

All operations return `Result<T>` for safe error handling:

```kotlin
repo.checkout("feature").onSuccess {
    println("Switched to feature branch")
}.onFailure { error ->
    when (error) {
        is BranchNotFoundException -> println("Branch not found")
        is WorkingDirectoryNotCleanException -> println("Please commit your changes")
        else -> println("Error: ${error.message}")
    }
}
```

## API Overview

### Repository Operations

```kotlin
// Initialize or open
val repo = Git.init(path).getOrThrow()
val repo = Git.open(path).getOrThrow()

// Add files
repo.add("file.txt")           // Single file
repo.add("*.kt")               // Glob pattern
repo.addAll()                  // All files

// Commit
repo.commit("message", author)
repo.commitAll("message", author)  // add + commit
```

### Branch Operations

```kotlin
// Create branch
repo.createBranch("feature")
repo.createBranch("release", fromCommit)

// List branches
val branches: List<BranchInfo> = repo.listBranches()

// Switch branch
repo.checkout("develop")

// Rename branch
repo.renameBranch("old", "new")

// Delete branch
repo.deleteBranch("temp")
```

### Repository State

```kotlin
// HEAD information
val oid: Oid? = repo.head.oid
val branch: BranchRef? = repo.head.branch
val isDetached: Boolean = repo.head.isDetached

// Working directory status
val clean: Boolean = repo.isClean
```

## Examples

### Complete Workflow

```kotlin
import kr.jmo.kgit.api.Git
import kr.jmo.kgit.core.objects.GitSignature
import java.nio.file.Path

fun main() {
    // Initialize new repository
    val repoPath = Path.of("my-project")
    val repo = Git.init(repoPath).getOrThrow()

    val author = GitSignature("Jane Doe", "jane@example.com")

    // Create initial files
    repoPath.resolve("README.md").writeText("# My Project")
    repoPath.resolve("src/Main.kt").apply {
        parent.toFile().mkdirs()
        writeText("fun main() { println(\"Hello\") }")
    }

    // Commit
    repo.addAll()
    val initial = repo.commit("Initial commit", author).getOrThrow()
    println("Created commit: ${initial.oid.sha}")

    // Create feature branch
    repo.createBranch("feature/new-api")
    repo.checkout("feature/new-api")

    // Work on feature
    repoPath.resolve("src/Api.kt").writeText("interface Api {}")
    repo.add("*.kt")
    repo.commit("Add API interface", author)

    // Back to main
    repo.checkout("main")

    // List all branches
    println("\nBranches:")
    repo.listBranches().forEach { branch ->
        val marker = if (branch.isCurrent) "*" else " "
        val oid = branch.oid?.sha?.take(7) ?: "no commits"
        println("$marker ${branch.name.padEnd(20)} $oid")
    }
}
```

### Using GitTestRepository for Testing

```kotlin
import kr.jmo.kgit.test.GitTestRepository
import kotlin.test.Test

class MyTest {
    @Test
    fun `test git workflow`() {
        GitTestRepository().use { test ->
            // Easy commit creation
            val commit1 = test.commitFile("file.txt", "content", "Add file")

            // Branch operations
            test.createBranch("feature")
            test.checkout("feature")

            // More commits
            test.commitFile("feature.kt", "code", "Add feature")

            // Assertions
            assertEquals("feature", test.repo.head.branch?.shortName)
            assertTrue(test.repo.isClean)
        }
    }
}
```

## Architecture

kgit is organized into three modules:

### kgit-core

Core Git implementation:
- **objects/**: Blob, Tree, Commit, Tag
- **storage/**: ObjectDB, RefDB, HeadManager, Index

### kgit-api

High-level, user-facing API:
- Repository operations
- Branch management
- Add/commit operations

### kgit-test

Testing utilities:
- `GitTestRepository` helper
- Test fixtures

## Design Principles

1. **Type Safety First**: Compile-time error prevention through types
2. **Kotlin Idioms**: `Result`, extension functions, sealed classes
3. **Progressive Disclosure**: Simple by default, powerful when needed
4. **Explicit Over Implicit**: Clear, predictable behavior

## Project Status

**Current Version**: 0.1.0-SNAPSHOT (Q1 2026 MVP)

### Implemented ✅
- Core object model (Blob, Tree, Commit, Tag)
- Storage layer (ObjectDB, refs, index)
- Repository init/open
- Add/commit operations
- Branch operations (create, delete, checkout)
- Comprehensive testing (159 tests)

### Planned 🚧
- Remote operations (clone, fetch, push)
- Merge & conflict resolution
- Rebase operations
- Git LFS support
- Kotlin/Native support

## Performance

kgit targets significant performance improvements over JGit:

**Goals** (vs JGit):
- Clone: 1.5x faster
- Commit: 2x faster
- Log: 3x faster
- Memory: 30% less

*Benchmarks coming soon*

## Requirements

- Kotlin 2.2.20+
- Java 21+
- Gradle 8.0+

## Contributing

Contributions are welcome! Please see [CONTRIBUTING.md](CONTRIBUTING.md) for guidelines.

### Development Setup

```bash
git clone https://github.com/yourusername/kgit.git
cd kgit
./gradlew build
./gradlew test
```

## License

Apache License 2.0 - see [LICENSE](LICENSE) for details.

## Acknowledgments

Inspired by:
- [JGit](https://www.eclipse.org/jgit/) - Git implementation in Java
- [libgit2](https://libgit2.org/) - Portable C implementation
- Git's design philosophy and internals

## Contact

- Issues: [GitHub Issues](https://github.com/yourusername/kgit/issues)
- Discussions: [GitHub Discussions](https://github.com/yourusername/kgit/discussions)

---

**kgit** - Making Git operations feel like Kotlin 🚀
