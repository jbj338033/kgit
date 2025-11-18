# Contributing to kgit

Thank you for your interest in contributing to kgit! This document provides guidelines and information for contributors.

## Code of Conduct

Be respectful, inclusive, and professional in all interactions.

## Getting Started

### Prerequisites

- Kotlin 2.2.20+
- Java 21+
- Gradle 8.0+
- Git

### Setup

1. Fork the repository
2. Clone your fork:
   ```bash
   git clone https://github.com/yourusername/kgit.git
   cd kgit
   ```
3. Build the project:
   ```bash
   ./gradlew build
   ```
4. Run tests:
   ```bash
   ./gradlew test
   ```

## Code Style

### Kotlin Style Guide

kgit follows Kotlin coding conventions with specific rules:

#### NO COMMENTS

**Critical**: kgit enforces a strict no-comments policy.

Code must be self-documenting through:
- Clear function and variable names
- Well-structured code
- Type-safe APIs that make intent obvious
- KDoc for public APIs only (documentation, not comments)

❌ **Not allowed**:
```kotlin
// This creates a new branch
val branch = createBranch("feature")

/* Multi-line
   comments */
```

✅ **Allowed**:
```kotlin
/**
 * Creates a new branch pointing to the specified commit.
 *
 * @param name The branch name
 * @param startPoint The commit to branch from
 * @return Result containing the new RefName
 */
fun createBranch(name: String, startPoint: Oid): Result<RefName>
```

#### Type Safety

Use value classes and sealed types:

```kotlin
@JvmInline
value class Oid(val sha: String)

sealed interface GitError {
    data class NotFound(val path: Path) : GitError
}
```

#### Kotlin Idioms

- Use `Result<T>` for operations that can fail
- Use `sealed` classes for variants
- Use `data` classes for immutable data
- Prefer `val` over `var`
- Use extension functions where appropriate

#### Naming Conventions

- Classes: `PascalCase`
- Functions: `camelCase`
- Properties: `camelCase`
- Constants: `UPPER_SNAKE_CASE`
- Value classes: descriptive names (e.g., `Oid`, `RefName`)

## Development Workflow

### Branching Strategy

- `main` - stable releases
- `develop` - integration branch
- `feature/*` - new features
- `fix/*` - bug fixes
- `docs/*` - documentation

### Making Changes

1. Create a feature branch:
   ```bash
   git checkout -b feature/my-feature
   ```

2. Make your changes

3. Write tests:
   ```kotlin
   @Test
   fun `descriptive test name`() {
       GitTestRepository().use { test ->
           // Arrange
           val commit = test.commitFile("file.txt", "content")

           // Act
           val result = test.repo.createBranch("feature")

           // Assert
           assertTrue(result.isSuccess)
       }
   }
   ```

4. Run tests:
   ```bash
   ./gradlew test
   ```

5. Check coverage:
   ```bash
   ./gradlew koverHtmlReport
   open build/reports/kover/html/index.html
   ```

### Commit Messages

Use clear, descriptive commit messages:

```
Add feature: branch deletion with protection

- Implement deleteBranch operation
- Add protection against deleting current branch
- Add tests for edge cases
```

Format:
- First line: summary (50 chars max)
- Blank line
- Detailed description if needed
- Use present tense ("Add feature" not "Added feature")

## Testing Requirements

### Test Coverage

- Minimum 80% code coverage
- All public APIs must have tests
- Test both success and failure paths

### Test Structure

Use the AAA pattern:

```kotlin
@Test
fun `operation succeeds with valid input`() {
    // Arrange
    GitTestRepository().use { test ->
        val commit = test.commitFile("file.txt", "content")

        // Act
        val result = test.repo.createBranch("feature")

        // Assert
        assertTrue(result.isSuccess)
    }
}
```

### Using GitTestRepository

Prefer `GitTestRepository` for integration tests:

```kotlin
GitTestRepository().use { test ->
    // Automatic setup and cleanup
    test.commitFile("file.txt", "content")
    test.createBranch("feature")
    test.checkout("feature")

    // Assertions
    assertEquals("feature", test.repo.head.branch?.shortName)
}
```

## Pull Request Process

1. Update TASKS.md if implementing planned features
2. Ensure all tests pass
3. Update documentation if needed
4. Create pull request with:
   - Clear title
   - Description of changes
   - Related issue number (if applicable)

### PR Checklist

- [ ] Tests added/updated
- [ ] All tests passing
- [ ] No comments in code (only KDoc for public APIs)
- [ ] Code follows Kotlin conventions
- [ ] Documentation updated (if needed)
- [ ] TASKS.md updated (if applicable)

## Project Structure

```
kgit/
├── kgit-core/           # Core Git implementation
│   ├── objects/         # Git objects (Blob, Tree, Commit, Tag)
│   └── storage/         # Storage layer (ObjectDB, RefDB, Index)
├── kgit-api/            # High-level API
│   ├── operations/      # Git operations
│   └── Repository.kt    # Main repository class
└── kgit-test/           # Testing utilities
    └── GitTestRepository.kt
```

## Error Handling

Always use `Result<T>` for operations that can fail:

```kotlin
fun checkout(branch: String): Result<Unit> = runCatching {
    // Validation
    if (!branchExists(branch)) {
        throw BranchNotFoundException(branch)
    }

    if (!repo.isClean) {
        throw WorkingDirectoryNotCleanException()
    }

    // Operation
    updateHead(branch)
}
```

Define specific exception types:

```kotlin
class BranchNotFoundException(val name: String) :
    Exception("Branch not found: $name")
```

## Performance Considerations

kgit targets high performance:

- Use lazy evaluation where possible
- Minimize object allocations
- Use `Sequence` for large collections
- Avoid unnecessary copying

## Documentation

### KDoc for Public APIs

All public APIs must have KDoc:

```kotlin
/**
 * Creates a new branch pointing to the specified commit.
 *
 * The branch is created but not checked out. Use [checkout]
 * to switch to the new branch.
 *
 * @param name The branch name (without refs/heads/ prefix)
 * @param startPoint The commit OID to branch from, or null for HEAD
 * @return Result containing the new RefName, or error
 * @throws NoBranchStartPointException if no commits exist and startPoint is null
 */
fun createBranch(name: String, startPoint: Oid? = null): Result<RefName>
```

### Examples

Add examples for complex features:

```kotlin
/**
 * Example:
 * ```kotlin
 * repo.createBranch("develop")
 * repo.checkout("develop")
 * ```
 */
```

## Issue Guidelines

When creating issues:

### Bug Reports

```markdown
**Description**
Clear description of the bug

**Steps to Reproduce**
1. Initialize repository
2. Create branch
3. ...

**Expected Behavior**
What should happen

**Actual Behavior**
What actually happens

**Environment**
- kgit version: 0.1.0
- Kotlin version: 2.2.20
- OS: macOS 14
```

### Feature Requests

```markdown
**Feature Description**
What feature you'd like to see

**Use Case**
Why this feature is useful

**Proposed API**
```kotlin
repo.newOperation()
```

**Alternatives Considered**
Other approaches you've thought about
```

## Release Process

(For maintainers)

1. Update version in `build.gradle.kts`
2. Update CHANGELOG.md
3. Create release tag
4. Publish to Maven Central

## Questions?

- Check existing issues and discussions
- Ask in GitHub Discussions
- Read the documentation in docs/

## License

By contributing, you agree that your contributions will be licensed under the Apache License 2.0.

Thank you for contributing to kgit! 🚀
