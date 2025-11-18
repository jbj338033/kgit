# Publishing Guide

⚠️ **중요: 이 문서는 2025년 6월 30일 이전 OSSRH 방식을 기준으로 작성되었습니다.**

**2025년 최신 방식은 [PUBLISHING-2025.md](./PUBLISHING-2025.md)를 참조하세요!**

---

Guide for publishing kgit to Maven Central (Legacy OSSRH method - deprecated).

## Prerequisites

1. **Sonatype Account**
   - Sign up at [Sonatype JIRA](https://issues.sonatype.org/)
   - Request access to `kr.jmo.kgit` groupId

2. **GPG Key** (for releases only, not required for SNAPSHOT)
   - Generate GPG key: `gpg --gen-key`
   - List keys: `gpg --list-keys`
   - Upload to keyserver: `gpg --keyserver keyserver.ubuntu.com --send-keys <KEY_ID>`

## Configuration

### 1. Create `~/.gradle/gradle.properties`

```properties
# Sonatype credentials
ossrhUsername=your-username
ossrhPassword=your-password

# GPG signing (for releases)
signing.gnupg.keyName=your-key-id
signing.gnupg.passphrase=your-passphrase
```

**Important**: Never commit these credentials!

### 2. Verify Configuration

Check that GPG is set up correctly:

```bash
gpg --list-keys
gpg --version
```

## Publishing

### Automated Publishing (Recommended)

The project has GitHub Actions workflows for automated publishing:

**Automatic SNAPSHOT Publishing:**
- Every push to `main` branch automatically publishes SNAPSHOT to Maven Central
- See `.github/workflows/ci.yml`

**Release Publishing:**
- Create and push a version tag (e.g., `v0.1.0`)
- The release workflow automatically builds, signs, and publishes to Maven Central
- Creates GitHub Release with release notes
- See `.github/workflows/release.yml`

For details, see [GitHub Actions Workflows README](.github/workflows/README.md).

### Manual Publishing

If you need to publish manually:

#### Publish SNAPSHOT to Maven Central

SNAPSHOT versions do NOT require signing:

```bash
./gradlew clean publishAllPublicationsToSonatypeRepository
```

Verify at: https://s01.oss.sonatype.org/content/repositories/snapshots/kr/jmo/kgit/

#### Publish SNAPSHOT to Maven Local

For local testing:

```bash
./gradlew clean publishToMavenLocal
```

Check: `~/.m2/repository/kr/jmo/kgit/`

#### Publish Release to Maven Central

Release versions REQUIRE GPG signing:

1. Update version in `build.gradle.kts`:
   ```kotlin
   version = "0.1.0"  // Remove -SNAPSHOT
   ```

2. Publish:
   ```bash
   ./gradlew clean publishAllPublicationsToSonatypeRepository
   ```

3. Log in to [Sonatype](https://s01.oss.sonatype.org/):
   - Find staging repository
   - Close the repository
   - Release the repository

4. Wait for sync to Maven Central (can take 10min-2hours)
5. Verify at: https://search.maven.org/search?q=kr.jmo.kgit

## Using Published Artifacts

### Gradle (Kotlin DSL)

**For SNAPSHOT versions**:

```kotlin
repositories {
    mavenCentral()
    maven("https://s01.oss.sonatype.org/content/repositories/snapshots/")
}

dependencies {
    implementation("kr.jmo.kgit:kgit-api:0.1.0-SNAPSHOT")
}
```

**For release versions**:

```kotlin
dependencies {
    implementation("kr.jmo.kgit:kgit-api:0.1.0")
}
```

### Maven

**For SNAPSHOT versions**:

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

**For release versions**:

```xml
<dependency>
    <groupId>kr.jmo.kgit</groupId>
    <artifactId>kgit-api</artifactId>
    <version>0.1.0</version>
</dependency>
```

## Available Artifacts

- `kr.jmo.kgit:kgit-core` - Core Git implementation
- `kr.jmo.kgit:kgit-api` - High-level API (recommended)
- `kr.jmo.kgit:kgit-test` - Testing utilities

## Troubleshooting

### Signing Errors

If you get "Cannot perform signing task because it has no configured signatory":

- Make sure `~/.gradle/gradle.properties` has signing properties
- For SNAPSHOT, signing is optional and will be skipped automatically
- For releases, signing is REQUIRED

### Authentication Errors

If you get 401 Unauthorized:

- Verify your Sonatype credentials
- Check that your account has access to the groupId

### GPG Issues

If GPG signing fails:

- Verify GPG is installed: `gpg --version`
- List keys: `gpg --list-secret-keys`
- Check passphrase is correct
- Try using legacy GPG if needed: `signing.gnupg.useLegacyGpg=true`

## Release Checklist

Before publishing a release:

- [ ] Update version in `build.gradle.kts` (remove -SNAPSHOT)
- [ ] Update CHANGELOG.md
- [ ] Run all tests: `./gradlew test`
- [ ] Build successfully: `./gradlew build`
- [ ] GPG key configured
- [ ] Sonatype credentials configured
- [ ] Publish to Maven Central
- [ ] Close and release staging repository
- [ ] Create Git tag: `git tag v0.1.0`
- [ ] Push tag: `git push origin v0.1.0`
- [ ] Create GitHub Release
- [ ] Bump version to next SNAPSHOT

## Continuous Integration

For CI/CD, configure secrets:

```yaml
env:
  OSSRH_USERNAME: ${{ secrets.OSSRH_USERNAME }}
  OSSRH_PASSWORD: ${{ secrets.OSSRH_PASSWORD }}
  SIGNING_KEY_ID: ${{ secrets.SIGNING_KEY_ID }}
  SIGNING_PASSWORD: ${{ secrets.SIGNING_PASSWORD }}
```

## Support

- [Maven Central Publishing Guide](https://central.sonatype.org/publish/publish-guide/)
- [Gradle Signing Plugin](https://docs.gradle.org/current/userguide/signing_plugin.html)
- [Issues](https://github.com/jmoutte/kgit/issues)
