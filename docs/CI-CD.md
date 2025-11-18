# CI/CD Setup

kgit uses GitHub Actions for automated continuous integration and deployment.

## Overview

The CI/CD pipeline provides:
- Automated builds and tests on every push/PR
- Code coverage reporting with Codecov
- Automatic SNAPSHOT publishing to Maven Central
- Automated release process with GPG signing
- GitHub Releases with auto-generated notes

## Workflows

### 1. CI Workflow (`.github/workflows/ci.yml`)

**Triggers:**
- Push to `main` or `develop` branches
- Pull requests to `main` or `develop` branches

**Jobs:**

#### Build Job
Runs on every push and PR:
- Checkout code
- Set up JDK 21 (Temurin distribution)
- Build project with Gradle
- Run all tests (159 tests across 3 modules)
- Generate Kover coverage report (XML format)
- Upload coverage to Codecov
- Archive test results as artifacts

#### Publish SNAPSHOT Job
Runs only on push to `main` branch (after build succeeds):
- Publishes SNAPSHOT version to Maven Central
- Requires: `OSSRH_USERNAME` and `OSSRH_PASSWORD` secrets
- Published to: https://s01.oss.sonatype.org/content/repositories/snapshots/

**Status:** All commits to main are automatically published as SNAPSHOT versions.

### 2. Release Workflow (`.github/workflows/release.yml`)

**Triggers:**
- Push of version tags (e.g., `v0.1.0`)

**Jobs:**

#### Release Job
- Checkout code
- Set up JDK 21
- Import GPG key for artifact signing
- Build and test project
- Sign artifacts with GPG
- Publish release to Maven Central staging
- Create GitHub Release with:
  - Auto-generated release notes
  - JAR artifacts attached
  - Version extracted from tag

**Status:** Ready for first release when version tag is created.

## Required Secrets

Configure these in GitHub repository settings (Settings → Secrets and variables → Actions):

### For CI (SNAPSHOT Publishing)
- **OSSRH_USERNAME**: Sonatype username
- **OSSRH_PASSWORD**: Sonatype password

### For Release (Additional)
- **GPG_PRIVATE_KEY**: GPG private key (ASCII armored)
- **GPG_PASSPHRASE**: GPG key passphrase
- **GPG_KEY_ID**: GPG key ID

### Auto-Provided
- **GITHUB_TOKEN**: Automatically provided by GitHub for creating releases

## Branch Strategy

```
main (production)
  └─ SNAPSHOT auto-published on every commit
  └─ Version tags trigger releases

develop (integration)
  └─ CI runs tests and coverage
  └─ No auto-publish

feature/* (development)
  └─ CI runs on PRs to develop/main
```

## Release Process

### Creating a Release

1. **Prepare Release:**
   ```bash
   # Update version (remove -SNAPSHOT)
   # In build.gradle.kts: version = "0.1.0"

   # Update CHANGELOG.md
   git add build.gradle.kts CHANGELOG.md
   git commit -m "Prepare release 0.1.0"
   git push
   ```

2. **Create Tag:**
   ```bash
   git tag v0.1.0
   git push origin v0.1.0
   ```

3. **Automated Steps:**
   - GitHub Actions builds and tests
   - Signs artifacts with GPG
   - Publishes to Maven Central staging
   - Creates GitHub Release

4. **Complete Release:**
   - Log in to [Sonatype](https://s01.oss.sonatype.org/)
   - Find staging repository (kr.jmo.kgit-XXXX)
   - Close the repository (validates artifacts)
   - Release the repository (syncs to Maven Central)
   - Wait 10min-2hours for Maven Central sync

5. **Post-Release:**
   ```bash
   # Bump to next SNAPSHOT version
   # In build.gradle.kts: version = "0.2.0-SNAPSHOT"
   git add build.gradle.kts
   git commit -m "Bump version to 0.2.0-SNAPSHOT"
   git push
   ```

### Verifying Releases

**SNAPSHOT versions:**
- Published to: https://s01.oss.sonatype.org/content/repositories/snapshots/kr/jmo/kgit/
- Available immediately after CI runs

**Release versions:**
- Staging: https://s01.oss.sonatype.org/ (requires login)
- Maven Central: https://search.maven.org/search?q=kr.jmo.kgit
- Available 10min-2hours after release

## Code Coverage

### Codecov Integration

The CI workflow automatically uploads coverage reports to Codecov.

**Setup:**
1. Sign up at [codecov.io](https://codecov.io/)
2. Add kgit repository
3. Coverage uploads automatically from CI

**Coverage Reports:**
- Current coverage: 80%+ (Kover minimum threshold)
- Reports available at: https://codecov.io/gh/jmoutte/kgit
- Coverage trend tracking over time

**Badge:**
```markdown
[![codecov](https://codecov.io/gh/jmoutte/kgit/branch/main/graph/badge.svg)](https://codecov.io/gh/jmoutte/kgit)
```

## Build Status Badges

Add these to README.md:

```markdown
[![CI](https://github.com/jmoutte/kgit/workflows/CI/badge.svg)](https://github.com/jmoutte/kgit/actions)
[![Maven Central](https://img.shields.io/maven-central/v/kr.jmo.kgit/kgit-api)](https://search.maven.org/search?q=kr.jmo.kgit)
[![codecov](https://codecov.io/gh/jmoutte/kgit/branch/main/graph/badge.svg)](https://codecov.io/gh/jmoutte/kgit)
```

## Local Testing

### Test Workflows Locally

Use [act](https://github.com/nektos/act) to test workflows locally:

```bash
# Install act
brew install act

# Run CI workflow
act push

# Run with secrets
act push --secret-file .secrets

# List available workflows
act -l
```

**Example `.secrets` file:**
```
OSSRH_USERNAME=your-username
OSSRH_PASSWORD=your-password
```

### Manual Verification

Before pushing tags, verify locally:

```bash
# Clean build
./gradlew clean build

# Run tests
./gradlew test

# Generate coverage
./gradlew koverXmlReport

# Check artifacts
./gradlew publishToMavenLocal
ls ~/.m2/repository/kr/jmo/kgit/
```

## Troubleshooting

### CI Build Fails

**Issue:** Tests fail in CI but pass locally
- Check JDK version (CI uses JDK 21 Temurin)
- Verify Gradle wrapper version matches
- Check for environment-specific issues

**Issue:** Coverage upload fails
- Non-blocking (won't fail CI)
- Verify Codecov repository is configured
- Check coverage report exists at `build/reports/kover/report.xml`

### SNAPSHOT Publishing Fails

**Issue:** 401 Unauthorized
- Verify `OSSRH_USERNAME` and `OSSRH_PASSWORD` secrets are set
- Check Sonatype account is active
- Confirm account has access to `kr.jmo.kgit` groupId

**Issue:** Artifacts not found on Sonatype
- Check workflow logs for errors
- Verify version ends with `-SNAPSHOT`
- Check repository URL is correct

### Release Publishing Fails

**Issue:** GPG signing fails
- Verify `GPG_PRIVATE_KEY` includes `-----BEGIN/END-----` markers
- Check `GPG_PASSPHRASE` is correct
- Ensure `GPG_KEY_ID` matches the exported key

**Issue:** Maven Central staging fails
- Check POM metadata is complete
- Verify sources and javadoc JARs are present
- Check GPG signatures are valid

**Issue:** GitHub Release creation fails
- Usually due to insufficient `GITHUB_TOKEN` permissions
- Check repository settings → Actions → General → Workflow permissions
- Should be set to "Read and write permissions"

## Performance

### Build Times

**Local development:**
- Clean build: ~15-20s
- Incremental build: ~3-5s
- Tests: ~2-3s (159 tests)

**CI builds:**
- Full build + test: ~2-3 minutes
- Coverage report: ~30s
- Publish SNAPSHOT: ~1 minute

### Optimization

To speed up CI builds:
- Gradle build cache enabled via `gradle/actions/setup-gradle@v3`
- Dependencies cached between runs
- Parallel test execution
- JVM daemon disabled in CI (single-use)

## Security

### Secret Management

**Best Practices:**
- Never commit secrets to repository
- Rotate credentials regularly
- Use separate credentials for CI vs local development
- Monitor Sonatype audit logs

**Secret Scopes:**
- Repository secrets: Available to all workflows
- Environment secrets: Available only to specific environments (future)

### GPG Key Security

**For Releases:**
- Store GPG private key securely
- Use strong passphrase
- Consider key expiration dates
- Revoke compromised keys immediately

**Upload to Keyserver:**
```bash
gpg --keyserver keyserver.ubuntu.com --send-keys YOUR_KEY_ID
```

## Monitoring

### GitHub Actions

**View Workflow Runs:**
- https://github.com/jmoutte/kgit/actions
- Filter by workflow: CI or Release
- Check logs for detailed output

**Notifications:**
- GitHub sends email on workflow failures
- Configure in: Settings → Notifications

### Maven Central

**Monitor Publishes:**
- SNAPSHOT: https://s01.oss.sonatype.org/content/repositories/snapshots/kr/jmo/kgit/
- Staging: https://s01.oss.sonatype.org/#stagingRepositories
- Maven Central: https://search.maven.org/search?q=kr.jmo.kgit

## Future Enhancements

Planned improvements:

- [ ] Deploy to GitHub Packages (in addition to Maven Central)
- [ ] Matrix builds (multiple JDK versions: 11, 17, 21)
- [ ] Performance benchmarks in CI (vs JGit)
- [ ] Automated dependency updates (Dependabot/Renovate)
- [ ] Automated changelog generation
- [ ] Slack/Discord notifications for releases
- [ ] Canary releases (alpha/beta channels)
- [ ] Kotlin/Native builds (macOS, Linux)

## Resources

- [GitHub Actions Documentation](https://docs.github.com/en/actions)
- [Gradle Publishing Guide](https://docs.gradle.org/current/userguide/publishing_maven.html)
- [Maven Central Publishing](https://central.sonatype.org/publish/)
- [Codecov Documentation](https://docs.codecov.com/)
- [act - Local Testing](https://github.com/nektos/act)
