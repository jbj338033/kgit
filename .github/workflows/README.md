# GitHub Actions Workflows

This directory contains CI/CD workflows for kgit.

## Workflows

### CI (`ci.yml`)

Runs on every push and pull request to `main` or `develop` branches.

**Steps:**
1. Checkout code
2. Set up JDK 21
3. Build project with Gradle
4. Run all tests
5. Generate code coverage report
6. Upload coverage to Codecov
7. Archive test results as artifacts

**Auto-publish SNAPSHOT:**
- When code is pushed to `main` branch, automatically publishes SNAPSHOT to Maven Central
- Requires `OSSRH_USERNAME` and `OSSRH_PASSWORD` secrets

### Release (`release.yml`)

Runs when a version tag is pushed (e.g., `v0.1.0`).

**Steps:**
1. Checkout code
2. Set up JDK 21
3. Import GPG key for artifact signing
4. Build and test project
5. Publish signed release to Maven Central
6. Create GitHub Release with auto-generated release notes
7. Attach JAR artifacts to release

**Required Secrets:**
- `OSSRH_USERNAME` - Sonatype username
- `OSSRH_PASSWORD` - Sonatype password
- `GPG_PRIVATE_KEY` - GPG private key for signing
- `GPG_PASSPHRASE` - GPG key passphrase
- `GPG_KEY_ID` - GPG key ID
- `GITHUB_TOKEN` - Automatically provided by GitHub

## Setting Up Secrets

### For CI/CD to work, configure these secrets in GitHub:

1. Go to repository Settings → Secrets and variables → Actions
2. Add the following secrets:

#### Maven Central Publishing
- **OSSRH_USERNAME**: Your Sonatype username
- **OSSRH_PASSWORD**: Your Sonatype password

#### GPG Signing (for releases only)
- **GPG_PRIVATE_KEY**: Export with `gpg --armor --export-secret-keys YOUR_KEY_ID`
- **GPG_PASSPHRASE**: Your GPG key passphrase
- **GPG_KEY_ID**: Your GPG key ID (from `gpg --list-keys`)

## Creating a Release

To create a new release:

1. Update version in `build.gradle.kts` (remove `-SNAPSHOT`)
2. Update `CHANGELOG.md`
3. Commit changes:
   ```bash
   git add build.gradle.kts CHANGELOG.md
   git commit -m "Prepare release 0.1.0"
   ```
4. Create and push tag:
   ```bash
   git tag v0.1.0
   git push origin v0.1.0
   ```
5. The `release.yml` workflow will automatically:
   - Build and test
   - Sign artifacts with GPG
   - Publish to Maven Central staging
   - Create GitHub Release

6. After workflow completes:
   - Log in to [Sonatype](https://s01.oss.sonatype.org/)
   - Close and release the staging repository

7. Bump version to next SNAPSHOT:
   ```bash
   # In build.gradle.kts: version = "0.2.0-SNAPSHOT"
   git add build.gradle.kts
   git commit -m "Bump version to 0.2.0-SNAPSHOT"
   git push
   ```

## Codecov Integration

The CI workflow uploads coverage reports to Codecov. To enable:

1. Sign up at [codecov.io](https://codecov.io/)
2. Add the kgit repository
3. Codecov will automatically receive coverage reports from CI runs
4. Add Codecov badge to README.md

## Workflow Status

Check workflow status:
- Visit: https://github.com/yourusername/kgit/actions
- Or add badges to README.md:
  ```markdown
  ![CI](https://github.com/yourusername/kgit/workflows/CI/badge.svg)
  ![Release](https://github.com/yourusername/kgit/workflows/Release/badge.svg)
  ```

## Local Testing

To test workflows locally, use [act](https://github.com/nektos/act):

```bash
# Install act
brew install act

# Run CI workflow
act push

# Run with secrets
act push --secret-file .secrets
```

## Troubleshooting

### SNAPSHOT publishing fails
- Verify `OSSRH_USERNAME` and `OSSRH_PASSWORD` secrets are set correctly
- Check Sonatype account has permission for `kr.jmo.kgit` groupId

### Release signing fails
- Verify GPG key is exported correctly (including `-----BEGIN/END-----` markers)
- Check passphrase is correct
- Ensure key ID matches the exported key

### Coverage upload fails
- This is non-blocking (won't fail CI)
- Check Codecov repository is configured correctly
- Verify coverage report exists at `build/reports/kover/report.xml`
