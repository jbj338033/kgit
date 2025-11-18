# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Remote operations (clone, fetch, push)
- Merge and conflict resolution
- Rebase operations
- Git LFS support
- Kotlin/Native support
- Performance benchmarks vs JGit

## [0.1.0-SNAPSHOT] - 2024-01-18

### Added

#### Core Object Model
- `Oid` value class for type-safe object IDs with SHA-1 computation
- `ObjectType` sealed class (Blob, Tree, Commit, Tag)
- `GitObject` interface for all Git objects
- `Blob` implementation for file contents
- `Tree` implementation with `TreeEntry` and `FileMode`
- `Commit` implementation with `GitSignature` and parent support
- `Tag` implementation for annotated tags

#### Storage Layer
- `GitDirectory` for .git structure initialization and management
- `ObjectDatabase` for reading/writing loose objects with zlib compression
- `RefDatabase` for branch and tag management
- `HeadManager` for symbolic and detached HEAD support
- `Index` for staging area (add/remove entries, read/write)
- `RefName` value class for type-safe ref names

#### Repository Operations
- `Git.init(path)` - Initialize new repository
- `Git.open(path)` - Open existing repository
- `Repository.add(pathspec)` - Stage files with glob pattern support
- `Repository.addAll()` - Stage all files
- `Repository.commit(message, author)` - Create commits
- `Repository.commitAll(message, author)` - Add and commit in one step
- `Repository.isClean` - Check working directory status
- `Repository.head` - Access HEAD information

#### Branch Operations
- `Repository.createBranch(name, startPoint)` - Create branches
- `Repository.deleteBranch(name)` - Delete branches with protection
- `Repository.renameBranch(oldName, newName)` - Rename branches
- `Repository.listBranches()` - List all branches with metadata
- `Repository.checkout(branch)` - Switch branches

#### Error Handling
- `Result<T>` based API for all operations
- Sealed `GitError` hierarchy:
  - `NotARepositoryException`
  - `RepositoryAlreadyExistsException`
  - `BranchNotFoundException`
  - `CannotDeleteCurrentBranchException`
  - `WorkingDirectoryNotCleanException`
  - `NoBranchStartPointException`
  - `ObjectNotFoundException`
  - `InvalidObjectException`
  - `CorruptedObjectException`

#### Testing
- `GitTestRepository` helper class for easy test writing
- 159 comprehensive tests:
  - 38 object model tests
  - 58 storage layer tests
  - 22 repository operation tests
  - 17 add/commit operation tests
  - 20 branch operation tests
  - 13 integration tests
- All tests passing with 100% success rate

#### Documentation
- Comprehensive README.md
- CONTRIBUTING.md with coding guidelines
- Quick Start guide
- Code examples (BasicUsage, BranchWorkflow)
- Detailed TASKS.md roadmap

#### Build & Infrastructure
- Multi-module Gradle project (kgit-core, kgit-api, kgit-test)
- Kotlin 2.2.20 with JVM 21
- Dependencies:
  - kotlinx-coroutines 1.8.0
  - kotlinx-io 0.3.1
  - kotlinx-serialization 1.6.2
  - Okio 3.7.0
  - Ktor client 2.3.7
  - Turbine 1.0.0
- Kover code coverage with 80% minimum threshold
- Maven Central publishing configuration (groupId: kr.jmo.kgit)
- **2025 Central Portal migration:**
  - Updated to new Central Portal API (ossrh-staging-api.central.sonatype.com)
  - Backward compatible with legacy OSSRH credentials
  - Support for both centralPortalUsername and ossrhUsername
- GitHub Actions CI/CD workflows:
  - Automated build, test, and coverage reporting on every push/PR
  - Automatic SNAPSHOT publishing to Maven Central on main branch
  - Release workflow with GPG signing for version tags
  - Codecov integration for coverage tracking
  - Updated for 2025 Central Portal
  - Comprehensive workflow documentation

### Design Principles

- **Type Safety**: Value classes (`Oid`, `RefName`) and sealed types
- **Kotlin Idioms**: `Result`, extension functions, DSL
- **Progressive Disclosure**: Simple tasks stay simple, complex tasks possible
- **No Comments Policy**: Self-documenting code, KDoc for public APIs only
- **Result-Based Error Handling**: All fallible operations return `Result<T>`

### Project Statistics

- Source Files: 19 (1,482 lines)
- Test Files: 13 (159 tests)
- Modules: 3 (kgit-core, kgit-api, kgit-test)
- Test Coverage: >80%
- Build Status: ✅ All tests passing

### Known Limitations

- No remote operations (clone, fetch, push) - planned for v0.2.0
- No merge/rebase support - planned for v0.2.0
- No pack file writing (read-only support) - planned for v0.2.0
- JVM only (Kotlin/Native planned for v0.3.0)
- Author detection limited to env vars, git config, and system defaults

## [0.0.1] - Initial Planning

### Added
- Project structure and PRD
- Architecture design
- Technology stack selection

---

## Version History

- **0.1.0-SNAPSHOT** - Q1 2026 MVP (Current)
- **0.2.0** - Q2 2026 - Polish & Advanced Features
- **0.3.0** - Q3 2026 - Growth & Multiplatform
- **1.0.0** - Q4 2026 - Stable Release

[Unreleased]: https://github.com/yourusername/kgit/compare/v0.1.0...HEAD
[0.1.0-SNAPSHOT]: https://github.com/yourusername/kgit/releases/tag/v0.1.0
[0.0.1]: https://github.com/yourusername/kgit/releases/tag/v0.0.1
