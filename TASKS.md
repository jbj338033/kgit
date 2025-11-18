# kgit - Implementation Tasks

Based on [PRD.md](./PRD.md)

---

## Q1 2026: Foundation (MVP)

### 1. Project Setup
- [x] Initialize Gradle multi-module project structure
  - [x] `kgit-core/` - Core Git implementation
  - [x] `kgit-api/` - High-level API
  - [x] `kgit-test/` - Testing utilities
- [x] Configure Kotlin 2.0+ with proper compiler settings
- [x] Set up dependencies:
  - [x] kotlinx-coroutines
  - [x] kotlinx-io
  - [x] kotlinx-serialization
  - [x] Okio (compression)
  - [x] Ktor client (networking)
- [x] Configure testing framework (Kotlin Test, Turbine)
- [x] Set up CI/CD pipeline (GitHub Actions)
  - [x] CI workflow for build, test, coverage, auto-publish SNAPSHOT
  - [x] Release workflow with GPG signing and GitHub releases
  - [x] Codecov integration for coverage tracking
  - [x] Comprehensive documentation in .github/workflows/README.md
- [x] Add code coverage reporting (80%+ target)

### 2. Core Object Model (`kgit-core/objects`)
- [x] Implement `Blob` object type
- [x] Implement `Tree` object type
- [x] Implement `Commit` object type
- [x] Implement `Tag` object type
- [x] Add object serialization/deserialization
- [x] Implement SHA-1 hashing for object IDs
- [x] Create `Oid` value class for type-safe object IDs

### 3. Storage Layer (`kgit-core/storage`)
- [x] Implement `.git` directory structure initialization
  - [x] GitDirectory class creates all necessary directories (objects, refs, heads, tags, hooks)
  - [x] Creates 256 object subdirectories (00-ff)
  - [x] Creates pack and info directories
  - [x] Initializes HEAD, config, and description files
  - [x] Includes findGitDirectory to traverse up directory tree
- [x] Implement ObjectDB (loose objects) - both read and write
  - [x] Write Git objects with zlib compression
  - [x] Read and decompress Git objects
  - [x] Parse Blob and Tree objects from storage
  - [x] Verify object integrity with OID checks
  - [x] Proper error handling (ObjectNotFoundException, CorruptedObjectException)
- [ ] Implement ObjectDB (pack files - read only)
- [x] Implement Refs management (branches, tags)
  - [x] RefName value class with validation
  - [x] Create/update/delete branches
  - [x] Create/delete tags
  - [x] Resolve refs to OIDs
  - [x] List all branches and tags
  - [x] Symbolic ref support
- [x] Implement HEAD management
  - [x] HeadManager class for HEAD operations
  - [x] Read HEAD (symbolic or detached)
  - [x] Point to branch (symbolic)
  - [x] Detach HEAD to specific commit
  - [x] Resolve HEAD to OID
  - [x] Get current branch
  - [x] Check if detached
- [x] Implement Index (staging area) read/write
  - [x] IndexEntry with mode, oid, path, fileSize, mtime
  - [x] Add/remove entries
  - [x] List all entries sorted by path
  - [x] Write to .git/index file with KGIT_INDEX_V1 format
  - [x] Load existing index on repository open
  - [x] Index clear operation
  - [x] Full tests for index operations
- [x] Add reference validation
  - [x] GitDirectoryTest: 12 tests
  - [x] ObjectDatabaseTest: 13 tests
  - [x] RefDatabaseTest: 20 tests
  - [x] HeadManagerTest: 13 tests
  - [x] Total: 58+ tests, all passing

### 4. Basic Repository Operations (`kgit-api/repository`)
- [x] Implement `Git.init(path)` - initialize new repository
  - [x] Creates new directory if needed
  - [x] Initializes .git structure via GitDirectory
  - [x] Returns Repository instance wrapped in Result
  - [x] Proper error handling (RepositoryAlreadyExistsException)
- [x] Implement `Git.open(path)` - open existing repository
  - [x] Finds .git directory traversing up from path
  - [x] Validates repository structure
  - [x] Returns Repository instance wrapped in Result
  - [x] Error handling (RepositoryNotFoundException, NotARepositoryException, InvalidRepositoryException)
- [x] Implement Repository class with core properties
  - [x] workDir, gitDir, objectDb, refDb, headManager properties
  - [x] Full integration with storage layer
- [x] Add `Repository.isClean` property
  - [x] Returns true for clean working directory
  - [x] Checks for unstaged and staged changes
  - [x] Currently returns true (index not yet implemented)
- [x] Add `Repository.head` accessor
  - [x] RepositoryHead class with oid, branch, isDetached properties
  - [x] BranchRef class with shortName, fullName, oid() method
  - [x] Symbolic and detached HEAD support
  - [x] Full integration with HeadManager and RefDatabase
- [x] Comprehensive tests
  - [x] GitTest: 9 tests for init/open operations
  - [x] RepositoryTest: 13 tests for repository properties and head
  - [x] Total: 22 new tests, all passing

### 5. Add & Commit Operations (`kgit-api/operations`)
- [x] Implement `Repository.add(pathspec)` with glob support
  - [x] AddOperation class with pattern matching
  - [x] Support for exact paths and glob patterns (*.txt, *.kt, etc.)
  - [x] Reads file content and creates Blob objects
  - [x] Stores blobs in ObjectDB
  - [x] Adds IndexEntry to staging area
  - [x] Preserves file mode (regular vs executable)
  - [x] Excludes .git directory from staging
- [x] Implement `Repository.addAll()`
  - [x] Adds all files in working directory recursively
  - [x] Handles subdirectories correctly
- [x] Implement `Repository.commit(message)`
  - [x] CommitOperation class
  - [x] Creates Tree from Index entries
  - [x] Creates Commit object with tree, parents, author, message
  - [x] Writes commit to ObjectDB
  - [x] Updates current branch ref (or detached HEAD)
  - [x] Clears index after successful commit
  - [x] Returns Commit object wrapped in Result
- [x] Add `Repository.commitAll(message)` convenience method
  - [x] Convenience method: addAll + commit in one operation
- [x] Implement author detection (git config, env vars)
  - [x] Checks environment variables: GIT_AUTHOR_NAME, GIT_AUTHOR_EMAIL
  - [x] Reads from .git/config file (user.name, user.email)
  - [x] Falls back to system username and hostname
  - [x] GitSignature creation with timestamp and timezone
- [x] Comprehensive tests (AddCommitTest: 17 tests)
  - [x] Add single file
  - [x] Add with glob patterns
  - [x] AddAll operation
  - [x] Blob storage verification
  - [x] Commit creation
  - [x] HEAD updates after commit
  - [x] Index clearing after commit
  - [x] Parent commit linkage
  - [x] CommitAll convenience
  - [x] isClean property behavior
  - [x] File mode preservation (executable vs regular)

### 6. Branch Operations (`kgit-api/operations`)
- [x] Implement `Repository.createBranch(name)`
  - [x] BranchOperation class
  - [x] Create branch from current HEAD by default
  - [x] Create branch from specific commit (startPoint parameter)
  - [x] Validation: requires at least one commit
  - [x] Returns RefName wrapped in Result
- [x] Implement `Repository.deleteBranch(name)`
  - [x] Delete branch by name
  - [x] Protection: cannot delete currently checked out branch
  - [x] Force parameter (for future use)
  - [x] Returns Result<Unit>
- [x] Implement `Repository.renameBranch(oldName, newName)`
  - [x] Renames branch by creating new and deleting old
  - [x] Updates HEAD if renaming current branch
  - [x] Returns new RefName wrapped in Result
- [x] Implement `Repository.listBranches()`
  - [x] Returns List<BranchInfo>
  - [x] BranchInfo contains: name, refName, oid, isCurrent flag
  - [x] Marks currently checked out branch
  - [x] Shows commit OID for each branch
- [x] Implement `Repository.checkout(branch)`
  - [x] Switch to existing branch
  - [x] Updates HEAD to point to branch
  - [x] Validation: branch must exist
  - [x] Validation: working directory must be clean
  - [x] Returns Result<Unit>
- [x] Comprehensive tests (BranchOperationsTest: 20 tests)
  - [x] Create branch from HEAD and specific commit
  - [x] Delete branch with protection
  - [x] Rename branch and HEAD update
  - [x] List branches with current marker
  - [x] Checkout with validations
  - [x] Multi-branch workflow
  - [x] All edge cases covered

### 7. Remote Operations - Basic (`kgit-core/protocol`)
- [ ] Implement HTTP protocol support
- [ ] Implement `Git.clone(url, path)` - basic version
- [ ] Implement `Repository.fetch(remote)`
- [ ] Implement `Repository.push(remote, branch)`
- [ ] Add authentication support (username/password, token)
- [ ] Implement progress reporting for clone/fetch/push

### 8. Error Handling (`kgit-api`)
- [ ] Define `GitError` sealed interface hierarchy:
  - [ ] `NotARepository`
  - [ ] `BranchNotFound`
  - [ ] `MergeConflict`
  - [ ] `AuthenticationFailed`
  - [ ] `NetworkError`
  - [ ] `InvalidObject`
- [ ] Ensure all operations return `Result<T>`
- [ ] Add helpful error messages with suggestions

### 9. Testing & Validation
- [x] Write unit tests for object model (38 tests in core module)
- [x] Write unit tests for storage layer (58 tests: GitDirectory, ObjectDatabase, RefDatabase, HeadManager)
- [x] Write unit tests for add/commit operations (17 tests)
- [x] Write unit tests for branch operations (20 tests)
- [x] Create `GitTestRepository` helper class (kgit-test module)
  - [x] AutoCloseable for automatic cleanup
  - [x] commitFile(name, content, message, author) - create single file commit
  - [x] commitFiles(files, message, author) - create multi-file commit
  - [x] createBranch(name, startPoint) - convenient branch creation
  - [x] checkout(branch) - convenient checkout
  - [x] writeFile/readFile/fileExists - file operations
  - [x] defaultAuthor() - consistent test author
  - [x] Automatic temp directory management
- [x] Write comprehensive integration tests (IntegrationTest: 13 tests)
  - [x] Complete workflow: init → add → commit → branch
  - [x] Multiple branches workflow
  - [x] Feature branch workflow
  - [x] Commit history chain validation
  - [x] Branch from specific commit
  - [x] Rename branch workflow
  - [x] Commit with multiple files
  - [x] Staged files cleared after commit
  - [x] Cannot checkout with uncommitted changes
  - [x] Delete non-current branch
  - [x] Repository state after operations
  - [x] commitAll convenience method
  - [x] All real-world scenarios covered
- [x] All 160 tests passing (38 + 58 + 22 + 17 + 20 + 13 + core tests)
- [x] Test coverage validates complete workflows end-to-end
- [ ] Set up benchmark harness (vs JGit)
- [x] GitTestRepository enables easy test writing

### 10. Documentation - MVP
- [x] Written comprehensive README.md
  - [x] Project overview and vision ("Git operations should feel native to Kotlin")
  - [x] Features list with checkmarks
  - [x] Quick Start section with basic usage
  - [x] Core Concepts (Type Safety, Progressive Disclosure, Result-based error handling)
  - [x] API Overview (Repository Operations, Branch Operations, Repository State)
  - [x] Complete workflow examples
  - [x] Using GitTestRepository for testing example
  - [x] Architecture overview (3 modules)
  - [x] Design principles
  - [x] Project status (implemented vs planned)
  - [x] Performance goals vs JGit
  - [x] Requirements, contributing, license, acknowledgments
- [x] Created Quick Start guide (docs/QUICKSTART.md)
  - [x] Installation instructions
  - [x] Your first repository (4-step tutorial)
  - [x] Common operations (opening repo, adding files, checking status, branches)
  - [x] Error handling patterns
  - [x] Complete example with full workflow
  - [x] Next steps and links
  - [x] Common patterns (helper functions, multiple files, validation)
  - [x] Tips (5 practical tips)
  - [x] Troubleshooting section
- [x] Added code examples (examples/)
  - [x] BasicUsage.kt - Simple repository initialization and commit
  - [x] BranchWorkflow.kt - Feature branch workflow demonstration
  - [x] Both examples are runnable and demonstrate real use cases
- [x] Written CONTRIBUTING.md
  - [x] Code of Conduct
  - [x] Getting Started (prerequisites, setup)
  - [x] Code Style (NO COMMENTS policy, Type Safety, Kotlin Idioms, Naming)
  - [x] Development Workflow (branching, making changes, testing)
  - [x] Commit message guidelines
  - [x] Testing Requirements (80% coverage, AAA pattern, GitTestRepository)
  - [x] Pull Request Process with checklist
  - [x] Project structure explanation
  - [x] Error handling guidelines
  - [x] Performance considerations
  - [x] Documentation requirements (KDoc)
  - [x] Issue guidelines (bug reports, feature requests)
  - [x] License information
- [x] Created CHANGELOG.md
  - [x] Version 0.1.0-SNAPSHOT with all implemented features
  - [x] Categorized by: Core Object Model, Storage Layer, Repository Operations, Branch Operations, Error Handling, Testing, Documentation, Build & Infrastructure
  - [x] Design Principles section
  - [x] Project Statistics
  - [x] Known Limitations
  - [x] Version History roadmap

---

## Q2 2026: Polish

### 11. Merge & Conflict Resolution
- [ ] Implement basic 3-way merge algorithm
- [ ] Implement `Repository.merge(branch)` returning `MergeResult`
- [ ] Define `MergeResult` sealed class:
  - [ ] `Success`
  - [ ] `Conflict`
  - [ ] `FastForward`
  - [ ] `AlreadyUpToDate`
- [ ] Implement conflict detection and reporting
- [ ] Add conflict resolution helpers
- [ ] Write merge tests with conflict scenarios

### 12. Log & History
- [ ] Implement `Repository.log()` returning `Sequence<Commit>`
- [ ] Add commit traversal with topological sorting
- [ ] Implement log filtering (author, date range, path)
- [ ] Add pagination support
- [ ] Optimize for performance (lazy loading)

### 13. Diff Implementation (`kgit-core/diff`)
- [ ] Implement Myers diff algorithm
- [ ] Add `Repository.diff()` for unstaged changes
- [ ] Add `Repository.diff(commit1, commit2)`
- [ ] Implement diff formatting (unified, patch)
- [ ] Add diff statistics

### 14. Advanced Remote Operations
- [ ] Implement SSH protocol support
- [ ] Add credential management (OS keychain integration?)
- [ ] Implement `Repository.pull()` (fetch + merge)
- [ ] Add force push with lease (`ForceMode.WithLease`)
- [ ] Implement tag push (`PushTags.All`)
- [ ] Add remote management (add, remove, list)

### 15. Kotlin Idioms Enhancement
- [ ] Add suspend functions for async operations
- [ ] Implement Flow for progress reporting
- [ ] Add extension functions (`Path.asRepository()`)
- [ ] Create property delegates for common patterns
- [ ] Add DSL for complex operations

### 16. Performance Optimization
- [ ] Profile critical paths (commit, log, clone)
- [ ] Implement zero-copy optimizations with ByteBuffer
- [ ] Add index caching
- [ ] Optimize object reading with lazy loading
- [ ] Implement parallel processing where applicable
- [ ] Run benchmarks vs JGit and document results

### 17. Enhanced Testing
- [ ] Add performance regression tests
- [ ] Test against real Git repositories
- [ ] Add stress tests (large repos, many commits)
- [ ] Test interoperability with Git CLI
- [ ] Add property-based testing where applicable

### 18. Comprehensive Documentation
- [ ] Create Cookbook with 30+ examples
- [ ] Document all public APIs with KDoc
- [ ] Add architectural overview (Deep Dive)
- [ ] Create migration guide from JGit
- [ ] Set up documentation site (Dokka)

---

## Q3 2026: Growth

### 19. Git LFS Support (`kgit-lfs/` module)
- [ ] Implement LFS pointer file detection
- [ ] Add LFS object download/upload
- [ ] Implement LFS locking protocol
- [ ] Add configuration management
- [ ] Test with real LFS repositories

### 20. Advanced Git Features
- [ ] Implement `Repository.rebase(onto)`
- [ ] Implement `Repository.cherryPick(commit)`
- [ ] Add interactive rebase support
- [ ] Implement stash operations
- [ ] Add reflog support
- [ ] Implement submodule basic operations

### 21. Kotlin/Native Support
- [ ] Set up Kotlin/Native build configuration
- [ ] Port platform-specific code (file I/O, networking)
- [ ] Test on Linux target
- [ ] Test on macOS target
- [ ] Document platform-specific limitations

### 22. Community & Ecosystem
- [ ] Set up Discord/Slack community
- [ ] Write CONTRIBUTING.md
- [ ] Add CODE_OF_CONDUCT.md
- [ ] Create issue templates
- [ ] Set up PR template
- [ ] Add good first issue labels
- [ ] Write blog post series on implementation

### 23. Advanced Error Handling
- [ ] Add error recovery suggestions
- [ ] Implement detailed error context
- [ ] Add error categorization (recoverable vs fatal)
- [ ] Improve error messages based on user feedback

---

## Q4 2026: Ecosystem

### 24. Gradle Plugin
- [ ] Create `kgit-gradle-plugin` module
- [ ] Implement basic Git operations in build scripts
- [ ] Add version bumping tasks
- [ ] Add release automation
- [ ] Publish to Gradle Plugin Portal
- [ ] Write plugin documentation

### 25. IDE Integration Samples
- [ ] Create IntelliJ IDEA plugin sample
- [ ] Document IDE integration patterns
- [ ] Add code completion examples
- [ ] Create refactoring examples

### 26. Kotlin Multiplatform Stability
- [ ] Finalize Kotlin/JS support (Node.js)
- [ ] Test all targets thoroughly
- [ ] Document platform-specific APIs
- [ ] Optimize for each platform

### 27. Advanced Features (Nice-to-have)
- [ ] Implement worktrees
- [ ] Add sparse checkout support
- [ ] Implement partial clone
- [ ] Add background fetch
- [ ] Support commit-graph
- [ ] Support multi-pack-index

### 28. Release Preparation
- [ ] Complete all documentation
- [ ] Finalize API (no breaking changes)
- [ ] Run full security audit
- [ ] Set up GitHub releases
- [ ] Prepare release notes
- [ ] Plan release announcement

### 29. 1.0 Release
- [ ] Publish to Maven Central
- [ ] Announce on Kotlin Slack
- [ ] Submit to Kotlin Weekly
- [ ] Post on Reddit (r/Kotlin)
- [ ] Write launch blog post
- [ ] Create demo videos

---

## Ongoing Tasks

### Quality Assurance
- [ ] Maintain 80%+ test coverage
- [ ] Zero critical bugs policy
- [ ] Regular dependency updates
- [ ] Security vulnerability scanning
- [ ] Performance monitoring

### Community Management
- [ ] Respond to issues within 48 hours
- [ ] Review PRs within 72 hours
- [ ] Monthly community updates
- [ ] Track adoption metrics
- [ ] Gather user feedback

### Marketing & Growth
- [ ] Submit to Kotlin Conf (talk proposal)
- [ ] Add to Awesome Kotlin list
- [ ] Cross-promote with related projects
- [ ] Write technical blog posts
- [ ] Create comparison guide (kgit vs JGit vs libgit2)

---

## Open Questions to Resolve

1. **Naming**: Final decision on `kgit` vs `kotlinx-git` vs `git-kt`
2. **Namespace**: Choose between `io.github.kgit`, `com.kgit`, `org.kgit`
3. **Credential Management**: OS keychain integration approach
4. **SSH Implementation**: JSch vs pure Kotlin implementation
5. **License**: Apache 2.0 or MIT?
6. **Pack Protocol**: Full implementation vs delegation to Git CLI?
7. **Object Storage**: Pack file write support priority?

---

## Success Metrics Tracking

### Technical Metrics
- [ ] Pass Git test suite for core operations
- [ ] Achieve benchmark parity with JGit
- [ ] Maintain zero critical bugs for 6 months
- [ ] Achieve 80%+ test coverage

### Adoption Metrics
- [ ] 1,000+ GitHub stars (first 6 months)
- [ ] 5+ open source projects using kgit
- [ ] Featured in Kotlin Weekly
- [ ] 10+ external contributors
- [ ] 10+ production use cases (first year)

### Developer Experience Metrics
- [ ] Average setup time < 5 minutes
- [ ] 90%+ positive API design feedback
- [ ] Documentation rated "excellent"
- [ ] Listed in Kotlin awesome list

---

## Priority Legend

**Phase 1 (Q1 2026)**: Essential for MVP - must have
**Phase 2 (Q2 2026)**: Polish and production-ready features
**Phase 3 (Q3 2026)**: Growth and advanced features
**Phase 4 (Q4 2026)**: Ecosystem and 1.0 release

Focus on completing each phase sequentially to ensure solid foundations.
