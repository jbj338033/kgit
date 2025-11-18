# kgit - Product Requirements Document

## Vision

**"Git operations should feel native to Kotlin"**

코틀린 개발자가 Git을 다룰 때 Java 시대의 장황함이 아닌, 코틀린의 간결함과 안전성을 그대로 느낄 수 있는 라이브러리.

---

## Goals

### Primary Goals
1. **Zero Learning Curve**: Git CLI를 아는 사람이라면 5분 안에 사용 가능
2. **Type-Safe by Default**: 컴파일 타임에 최대한 많은 오류 방지
3. **Performance**: JGit보다 빠르고, 메모리 효율적
4. **Kotlin-First**: 코루틴, Flow, Result, DSL 등 코틀린 관용구 적극 활용

### Success Metrics
- GitHub Stars 1,000+ (첫 6개월)
- 실제 프로덕션 사용 사례 10+ (첫 1년)
- JGit 대비 벤치마크 우위
- "Kotlin awesome list"에 등재

---

## Target Users

### Primary
- **Kotlin Backend Developers**: CI/CD, 자동화 스크립트, Git 기반 툴 제작
- **Android Developers**: 앱 내 Git 기능 (코드 에디터, Git 클라이언트)
- **Tool Developers**: Gradle 플러그인, IDE 플러그인, Git 툴링

### Secondary
- Kotlin Multiplatform 개발자
- DevOps/SRE (Kotlin 스크립트로 Git 자동화)

---

## Core Features (MVP)

### Phase 1: Essential Operations
```kotlin
// Clone
val repo = Git.clone("https://github.com/user/repo.git", "/path")

// Commit
repo.add("*.kt")
    .commit("Add kotlin files")
    .getOrThrow()

// Push/Pull
repo.push().onFailure { error ->
    when (error) {
        is GitError.AuthenticationFailed -> // handle
        is GitError.NetworkError -> // handle
    }
}

// Branch operations
repo.checkout("feature-branch")
repo.createBranch("new-feature")
```

### Phase 2: Advanced Features
- Merge, Rebase, Cherry-pick
- Submodules
- Git LFS
- Sparse checkout
- Worktrees

### Phase 3: Modern Git
- Partial clone
- Background fetch
- Commit-graph
- Multi-pack-index

---

## API Design Principles

### 1. **Progressive Disclosure**
```kotlin
// Simple tasks = simple code
repo.commitAll("Quick fix")

// Complex tasks = more control
repo.commit {
    message = "Detailed work"
    author = Author("John", "john@example.com")
    amend = true
    noVerify = true
    pathSpec = listOf("src/**/*.kt")
}
```

### 2. **Type Safety**
```kotlin
// Compile-time safety
@JvmInline value class BranchName(val value: String)
@JvmInline value class Oid(val sha: String)

// Exhaustive when
when (val result = repo.merge("feature")) {
    is MergeResult.Success -> println("Merged: ${result.commit}")
    is MergeResult.Conflict -> println("Conflicts: ${result.files}")
    is MergeResult.FastForward -> println("Fast-forwarded")
    is MergeResult.AlreadyUpToDate -> println("Up to date")
}
```

### 3. **Kotlin Idioms**
```kotlin
// Result type for error handling
fun commit(message: String): Result<Commit>

// Suspend for async operations
suspend fun push(remote: String = "origin")

// Flow for progress
fun clone(url: String): Flow<CloneProgress>

// Sequences for lazy iteration
fun log(): Sequence<Commit>

// Extension functions
fun Path.asRepository(): Repository?
val Repository.isClean: Boolean
```

### 4. **Sensible Defaults**
```kotlin
// Auto-detect common scenarios
repo.push() // remote="origin", branch=current

// But allow customization
repo.push(
    remote = "upstream",
    branch = "main",
    force = ForceMode.WithLease,
    tags = PushTags.All
)
```

### 5. **Discoverable API**
```kotlin
// IDE autocomplete-friendly
repo.branch. // createBranch, deleteBranch, renameBranch, listBranches
repo.remote. // addRemote, removeRemote, listRemotes, fetchFrom
repo.tag.    // createTag, deleteTag, listTags
```

---

## Code Examples

### Example 1: CI/CD Script
```kotlin
#!/usr/bin/env kotlin

@file:Repository("https://repo1.maven.org/maven2")
@file:DependsOn("io.github.kgit:kgit-core:1.0.0")

import io.github.kgit.*

suspend fun main() {
    val repo = Git.open(".")
    
    // Check if working directory is clean
    require(repo.isClean) { "Working directory has uncommitted changes" }
    
    // Bump version
    val version = bumpVersion()
    
    // Commit and tag
    repo.commitAll("Release v$version")
        .andThen { repo.createTag("v$version") }
        .andThen { repo.push(tags = PushTags.All) }
        .onSuccess { println("✅ Released v$version") }
        .onFailure { error -> 
            println("❌ Release failed: ${error.message}")
            exitProcess(1)
        }
}
```

### Example 2: Git Client App
```kotlin
class GitViewModel(private val repoPath: Path) : ViewModel() {
    private val repo = Git.open(repoPath)
    
    val commits = repo.log()
        .take(50)
        .map { it.toUiModel() }
        .asFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    
    val currentBranch = repo.head.branch
    
    fun commitChanges(message: String) = viewModelScope.launch {
        repo.commitAll(message)
            .onSuccess { _events.emit(Event.CommitSuccess) }
            .onFailure { _events.emit(Event.Error(it)) }
    }
    
    fun pushWithProgress() = repo.pushWithProgress()
        .onEach { progress -> _pushProgress.value = progress }
        .catch { error -> _events.emit(Event.Error(error)) }
        .launchIn(viewModelScope)
}
```

### Example 3: Testing Helper
```kotlin
class GitTestRepository : AutoCloseable {
    private val tempDir = Files.createTempDirectory("test-repo")
    val repo = Git.init(tempDir)
    
    fun commitFile(name: String, content: String): Commit {
        tempDir.resolve(name).writeText(content)
        return repo.add(name).commit("Add $name").getOrThrow()
    }
    
    override fun close() {
        tempDir.toFile().deleteRecursively()
    }
}

@Test
fun `test merge conflict resolution`() = runTest {
    GitTestRepository().use { test ->
        val main = test.commitFile("file.txt", "main content")
        test.repo.createBranch("feature")
        test.commitFile("file.txt", "main update")
        
        test.repo.checkout("feature")
        test.commitFile("file.txt", "feature update")
        
        val result = test.repo.merge("main")
        assertIs<MergeResult.Conflict>(result)
    }
}
```

---

## Technical Architecture

### Module Structure
```
kgit/
├── kgit-core/              # Core Git implementation
│   ├── objects/            # Blob, Tree, Commit, Tag
│   ├── protocol/           # Pack protocol, HTTP/SSH
│   ├── storage/            # Refs, Index, ObjectDB
│   └── diff/               # Diff algorithms
├── kgit-api/               # High-level API
│   ├── repository/         # Repository DSL
│   ├── operations/         # Commit, Merge, Rebase
│   └── extensions/         # Kotlin extensions
├── kgit-lfs/               # Git LFS support
└── kgit-test/              # Testing utilities
```

### Technology Stack
- **Language**: Kotlin 2.0+
- **Async**: Coroutines, Flow
- **I/O**: kotlinx-io (multiplatform)
- **Serialization**: kotlinx-serialization
- **Compression**: Okio
- **Networking**: Ktor client
- **Testing**: Kotlin Test, Turbine

### Platform Support
- **Phase 1**: JVM (target: Java 11+)
- **Phase 2**: Kotlin/Native (Linux, macOS)
- **Phase 3**: Kotlin/JS (Node.js)

---

## Error Handling Philosophy

### Predictable Errors
```kotlin
sealed interface GitError {
    data class NotARepository(val path: Path) : GitError
    data class BranchNotFound(val branch: BranchName) : GitError
    data class MergeConflict(val conflicts: List<ConflictFile>) : GitError
    data class AuthenticationFailed(val remote: String) : GitError
    data class NetworkError(val cause: Throwable) : GitError
    data class InvalidObject(val oid: Oid) : GitError
}

// Always use Result for operations that can fail
fun checkout(branch: String): Result<Unit>
fun merge(branch: String): Result<MergeResult>
```

### Helpful Error Messages
```kotlin
GitError.MergeConflict(
    conflicts = listOf(
        ConflictFile("src/Main.kt", lines = 45..67)
    ),
    suggestion = """
        Resolve conflicts in the following files:
          • src/Main.kt (lines 45-67)
        
        Then run:
          repo.add("src/Main.kt")
          repo.commit("Merge feature")
    """.trimIndent()
)
```

---

## Performance Targets

### Benchmarks vs JGit
- Clone: 1.5x faster
- Commit: 2x faster
- Log (1000 commits): 3x faster
- Memory usage: 30% less

### Optimization Strategies
- Zero-copy with ByteBuffer
- Lazy loading (commits, trees)
- Parallel object processing
- Index caching
- Native implementation for hot paths

---

## Documentation Strategy

### Four-Level Docs
1. **Quick Start** (5분): Clone → Commit → Push
2. **Cookbook** (실전 예제): 30+ common scenarios
3. **API Reference** (KDoc): 모든 public API
4. **Deep Dive** (내부 구조): Git 구현 세부사항

### Interactive Playground
```kotlin
// Online Kotlin Playground에서 바로 실행
import io.github.kgit.*

suspend fun main() {
    val repo = Git.clone("https://github.com/kgit/example.git")
    println("Latest commit: ${repo.head.message}")
}
```

---

## Migration Path from JGit

### Compatibility Layer (Optional)
```kotlin
// JGit users를 위한 familiar API
import io.github.kgit.compat.jgit.*

val git = JGit.open("/path/to/repo")
git.add().addFilepattern("*.kt").call()
git.commit().setMessage("Migrating to kgit").call()

// 점진적으로 kgit API로 전환
import io.github.kgit.*

val repo = Git.open("/path/to/repo")
repo.add("*.kt").commit("Using kgit now")
```

---

## Community & Ecosystem

### Day 1
- GitHub repo with comprehensive README
- Discord/Slack community
- Contributing guidelines
- Code of conduct

### Month 3
- Gradle plugin: `id("io.github.kgit")`
- IntelliJ IDEA plugin sample
- Integration with kotlin-scripting

### Month 6
- Kotlin Conf talk submission
- Blog series on implementation
- Comparison guide: kgit vs JGit vs libgit2

---

## Non-Goals (V1)

- ❌ Git GUI client
- ❌ GitHub/GitLab API wrapper
- ❌ Git server implementation
- ❌ Git internals교육 도구
- ❌ 100% Git CLI 기능 호환 (실용적인 80%에 집중)

---

## Success Criteria

### Technical
- [ ] Pass Git test suite (core operations)
- [ ] Benchmark parity with JGit
- [ ] Zero critical bugs in 6 months
- [ ] 80%+ test coverage

### Adoption
- [ ] 5+ open source projects using kgit
- [ ] Featured in Kotlin Weekly
- [ ] 1,000+ stars on GitHub
- [ ] 10+ external contributors

### Developer Experience
- [ ] Average setup time < 5 minutes
- [ ] 90%+ positive feedback on API design
- [ ] Documentation rated "excellent"

---

## Roadmap

### Q1 2026: Foundation (MVP)
- Core object model (Blob, Tree, Commit)
- Local operations (add, commit, branch, checkout)
- Basic remote operations (clone, fetch, push)
- Result-based error handling

### Q2 2026: Polish
- Merge & conflict resolution
- Comprehensive testing
- Documentation & examples
- Performance optimization

### Q3 2026: Growth
- Git LFS support
- Advanced features (rebase, cherry-pick)
- Kotlin/Native support
- Community building

### Q4 2026: Ecosystem
- Gradle plugin
- IDE integration samples
- Multiplatform stability
- 1.0 Release

---

## Open Questions

1. **Naming**: `kgit` vs `kotlinx-git` vs `git-kt`?
2. **Namespace**: `io.github.kgit` vs `com.kgit` vs `org.kgit`?
3. **Credential management**: Integrate with OS keychain?
4. **SSH**: Use JSch or pure Kotlin implementation?
5. **License**: Apache 2.0 or MIT?

---

## Conclusion

kgit은 단순한 JGit 래퍼가 아닌, 코틀린 개발자를 위한 **Git 라이브러리의 재상상**입니다.

**Core Philosophy**:
- Simple things should be simple
- Complex things should be possible
- Everything should be type-safe
- Kotlin idioms should feel natural

Let's make Git operations feel like Kotlin. 🚀