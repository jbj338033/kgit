# Quick Start Guide

Get started with kgit in 5 minutes.

## Installation

Add kgit to your `build.gradle.kts`:

```kotlin
dependencies {
    implementation("kr.jmo.kgit:kgit-api:0.1.0-SNAPSHOT")
}
```

## Your First Repository

### 1. Initialize a Repository

```kotlin
import kr.jmo.kgit.api.Git
import java.nio.file.Path

val repo = Git.init(Path.of("my-repo")).getOrThrow()
```

### 2. Configure Author

```kotlin
import kr.jmo.kgit.core.objects.GitSignature

val author = GitSignature(
    name = "Your Name",
    email = "your.email@example.com"
)
```

### 3. Create and Commit Files

```kotlin
// Create a file
Path.of("my-repo/README.md").writeText("# My Project")

// Add and commit
repo.add("README.md")
repo.commit("Initial commit", author)

// Or do both at once
repo.commitAll("Initial commit", author)
```

### 4. Work with Branches

```kotlin
// Create a new branch
repo.createBranch("develop")

// Switch to it
repo.checkout("develop")

// Make changes
Path.of("my-repo/feature.kt").writeText("fun feature() {}")
repo.add("*.kt")
repo.commit("Add feature", author)

// List branches
repo.listBranches().forEach { branch ->
    val marker = if (branch.isCurrent) "*" else " "
    println("$marker ${branch.name}")
}
```

## Common Operations

### Opening Existing Repository

```kotlin
val repo = Git.open(Path.of("existing-repo")).getOrThrow()
```

### Adding Files

```kotlin
// Single file
repo.add("file.txt")

// Glob pattern
repo.add("*.kt")
repo.add("src/**/*.java")

// All files
repo.addAll()
```

### Checking Status

```kotlin
// Is working directory clean?
if (repo.isClean) {
    println("No changes")
} else {
    println("You have uncommitted changes")
}

// Current branch
val currentBranch = repo.head.branch?.shortName
println("On branch: $currentBranch")

// Current commit
val commit = repo.head.oid
println("HEAD at: ${commit?.sha?.take(7)}")
```

### Branch Operations

```kotlin
// Create branch from specific commit
val oldCommit = repo.head.oid!!
repo.createBranch("hotfix", oldCommit)

// Rename branch
repo.renameBranch("master", "main")

// Delete branch (not current)
repo.deleteBranch("temp-branch")
```

## Error Handling

kgit uses `Result<T>` for safe error handling:

```kotlin
repo.checkout("non-existent").onSuccess {
    println("Switched branch")
}.onFailure { error ->
    println("Failed: ${error.message}")
}

// Or with exceptions
try {
    repo.checkout("feature").getOrThrow()
} catch (e: Exception) {
    println("Error: ${e.message}")
}
```

## Complete Example

```kotlin
import kr.jmo.kgit.api.Git
import kr.jmo.kgit.core.objects.GitSignature
import java.nio.file.Path
import kotlin.io.path.writeText

fun main() {
    // Setup
    val repoPath = Path.of("my-project")
    val repo = Git.init(repoPath).getOrThrow()
    val author = GitSignature("Jane", "jane@example.com")

    // Initial commit
    repoPath.resolve("README.md").writeText("# My Project")
    repo.commitAll("Initial commit", author)

    // Feature branch
    repo.createBranch("feature")
    repo.checkout("feature")

    // Work on feature
    repoPath.resolve("feature.kt").writeText("fun feature() = println(\"Hi\")")
    repo.add("*.kt")
    repo.commit("Add feature", author)

    // Back to main
    repo.checkout("main")

    // Status
    println("Clean: ${repo.isClean}")
    println("Branch: ${repo.head.branch?.shortName}")
    println("Branches:")
    repo.listBranches().forEach {
        println("  ${if (it.isCurrent) "*" else " "} ${it.name}")
    }
}
```

## Next Steps

- Read the [API Documentation](API.md)
- Explore [Examples](../examples/)
- Check [TASKS.md](../TASKS.md) for roadmap
- See [CONTRIBUTING.md](../CONTRIBUTING.md) to contribute

## Common Patterns

### Repository Setup Helper

```kotlin
fun setupRepo(path: Path, authorName: String, authorEmail: String) =
    Git.init(path).getOrThrow() to
    GitSignature(authorName, authorEmail)

val (repo, author) = setupRepo(
    Path.of("my-repo"),
    "John Doe",
    "john@example.com"
)
```

### Committing Multiple Files

```kotlin
val files = listOf("file1.kt", "file2.kt", "README.md")

files.forEach { repo.add(it) }
repo.commit("Add multiple files", author)

// Or use commitAll
repo.commitAll("Add all files", author)
```

### Checking Out with Validation

```kotlin
fun safeCheckout(repo: Repository, branch: String): Boolean {
    if (!repo.isClean) {
        println("Please commit your changes first")
        return false
    }

    return repo.checkout(branch).isSuccess
}
```

## Tips

1. **Always check `Result`**: Operations return `Result<T>`, handle errors appropriately
2. **Use `GitTestRepository`** for testing your code
3. **Keep commits atomic**: One logical change per commit
4. **Use meaningful messages**: Future you will thank you
5. **Check `isClean`** before switching branches

## Troubleshooting

### "Not a git repository"

Make sure you're in the right directory or the repository is initialized:

```kotlin
val repo = Git.open(Path.of(".")).getOrElse {
    Git.init(Path.of(".")).getOrThrow()
}
```

### "Working directory not clean"

Commit your changes before checkout:

```kotlin
if (!repo.isClean) {
    repo.commitAll("WIP", author)
}
repo.checkout("other-branch")
```

### "Branch already exists"

Check if branch exists before creating:

```kotlin
val branches = repo.listBranches().map { it.name }
if ("feature" !in branches) {
    repo.createBranch("feature")
}
```

## More Help

- [Full API Reference](API.md)
- [Examples](../examples/)
- [GitHub Issues](https://github.com/yourusername/kgit/issues)
