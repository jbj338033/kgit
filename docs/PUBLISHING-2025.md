# Maven Central 배포 가이드 (2025년 최신)

## ⚠️ 중요 변경사항 (2025년)

**2025년 6월 30일부로 기존 OSSRH가 완전히 종료**되고 **Central Portal**로 완전히 이전되었습니다.

- ❌ 구버전: `s01.oss.sonatype.org` (종료됨)
- ✅ 신버전: `central.sonatype.com` + OSSRH Staging API

---

## 1단계: Central Portal 계정 생성

### 계정 만들기

1. **https://central.sonatype.com** 접속
2. "Sign In" 클릭
3. 계정 생성 방법 선택:
   - **Google 계정으로 로그인** (추천)
   - **GitHub 계정으로 로그인** (추천)
   - 또는 사용자명/비밀번호 직접 생성

4. **이메일 인증 필수!** 가입 시 입력한 이메일로 인증 메일이 발송됩니다.

### 중요 사항

- ✅ 소셜 로그인(Google/GitHub)이 가장 간편합니다
- ⚠️ 사용자명은 한번 정하면 변경 불가
- ⚠️ 배포한 아티팩트는 수정/삭제 불가 (불변)
- 📧 유효한 이메일 주소 필수

---

## 2단계: 네임스페이스(Namespace) 등록

네임스페이스 = GroupId (예: `kr.jmo.kgit`)

### 네임스페이스 선택 가이드

**GitHub 기반 (가장 쉬움) - 추천:**
```
io.github.yourusername
```
예: `io.github.jmoutte`

**도메인 기반 (도메인 소유 시):**
```
kr.jmo.kgit
com.example.myproject
```

**다른 옵션:**
```
io.gitlab.username
com.gitlab.username
```

### 네임스페이스 등록 절차

1. **Central Portal에 로그인**
   - https://central.sonatype.com/publishing/namespaces 접속

2. **"Add Namespace" 클릭**

3. **Namespace 입력 및 검증 방법 선택:**

   **A. GitHub 기반 (가장 쉬움):**
   - Namespace: `io.github.yourusername`
   - 검증 방법: GitHub 계정 연동으로 자동 검증
   - GitHub 저장소 소유권으로 증명

   **B. 도메인 기반 (예: kr.jmo.kgit):**
   - Namespace: `kr.jmo.kgit`
   - 검증 방법 선택:
     - DNS TXT 레코드 추가
     - 또는 웹사이트에 검증 파일 업로드

   예시 - DNS TXT 레코드:
   ```
   _central-publishing-verification.jmo.kr TXT "your-verification-code"
   ```

4. **검증 완료 대기**
   - GitHub: 즉시
   - 도메인: DNS 전파 후 몇 시간 (보통 1-2시간)

5. **승인 확인**
   - 이메일로 승인 알림 수신
   - Namespaces 페이지에서 "Verified" 상태 확인

---

## 3단계: GPG 키 생성

Maven Central은 보안을 위해 **모든 아티팩트에 GPG 서명 필수**입니다.

### GPG 설치

```bash
# macOS
brew install gnupg

# 설치 확인
gpg --version
```

### GPG 키 생성

```bash
gpg --full-generate-key
```

**설정값:**
1. 키 종류: `(1) RSA and RSA` (Enter)
2. 키 크기: `4096` 입력
3. 유효 기간: `0` (만료 없음) 또는 원하는 기간
4. 실명 입력: 예) `JMO`
5. 이메일: 예) `jmo@example.com` (Central Portal 가입 이메일과 동일 권장)
6. 코멘트: (Enter - 생략 가능)
7. **패스프레이즈 입력**: 강력한 비밀번호 설정 (반드시 기억!)

### GPG 키 확인

```bash
gpg --list-secret-keys --keyid-format=long
```

**출력 예시:**
```
sec   rsa4096/ABCD1234EFGH5678 2025-01-18 [SC]
      1234567890ABCDEF1234567890ABCDEF12345678
uid                 [ultimate] JMO <jmo@example.com>
ssb   rsa4096/5678IJKL9012MNOP 2025-01-18 [E]
```

**키 ID 확인:**
- 짧은 형식: `ABCD1234EFGH5678` (sec 라인의 슬래시 뒤)
- 긴 형식: `1234567890ABCDEF1234567890ABCDEF12345678` (전체 지문)

### Private Key 내보내기 (ASCII 형식)

```bash
# ABCD1234EFGH5678를 실제 키 ID로 교체
gpg --armor --export-secret-keys ABCD1234EFGH5678
```

**출력 복사 (전체):**
```
-----BEGIN PGP PRIVATE KEY BLOCK-----

lQdGBGabc... (매우 긴 암호화 텍스트)
...
-----END PGP PRIVATE KEY BLOCK-----
```

⚠️ **이 내용을 안전하게 보관하세요!** (GitHub Secrets에 저장할 것입니다)

### 공개 키를 키서버에 업로드

```bash
gpg --keyserver keyserver.ubuntu.com --send-keys ABCD1234EFGH5678
```

이 과정이 필요한 이유: Maven Central이 서명을 검증할 수 있도록 공개 키가 키서버에 있어야 합니다.

**검증:**
```bash
# 몇 분 후 확인
gpg --keyserver keyserver.ubuntu.com --search-keys jmo@example.com
```

---

## 4단계: Central Portal 토큰 생성

### 토큰 생성

1. **https://central.sonatype.com/account** 접속
2. **"Generate User Token"** 클릭
3. 토큰 생성됨 - **반드시 복사해서 보관!**

**생성된 토큰 형식:**
```
Username: AbCdEfGh
Password: very-long-random-token-string-here
```

⚠️ **이 토큰은 한 번만 표시됩니다!** 다시 볼 수 없으니 즉시 복사하세요.

### 로컬 개발 환경 설정

`~/.gradle/gradle.properties` 파일 생성/수정:

```bash
nano ~/.gradle/gradle.properties
```

**내용 추가:**
```properties
# Central Portal credentials (새 방식)
centralPortalUsername=AbCdEfGh
centralPortalPassword=very-long-random-token-string-here

# GPG signing
signing.gnupg.keyName=ABCD1234EFGH5678
signing.gnupg.passphrase=your-gpg-passphrase
```

**⚠️ 절대 Git에 커밋하지 마세요!**

---

## 5단계: Gradle 설정 업데이트 (2025년 방식)

✅ **이 프로젝트는 이미 2025년 방식으로 업데이트되어 있습니다!**

### 변경된 내용

**구버전 (OSSRH - 2025년 6월 30일 종료):**
```kotlin
maven {
    name = "sonatype"
    url = uri("https://s01.oss.sonatype.org/service/local/staging/deploy/maven2/")
    credentials {
        username = findProperty("ossrhUsername")
        password = findProperty("ossrhPassword")
    }
}
```

**신버전 (Central Portal - 2025년 이후):**
```kotlin
maven {
    name = "central"
    url = uri("https://ossrh-staging-api.central.sonatype.com/service/local/staging/deploy/maven2/")
    credentials {
        username = findProperty("centralPortalUsername")
            ?: findProperty("ossrhUsername")  // 하위 호환성
        password = findProperty("centralPortalPassword")
            ?: findProperty("ossrhPassword")   // 하위 호환성
    }
}
```

### 핵심 변경사항

1. **URL 변경:**
   - ❌ `s01.oss.sonatype.org` (종료됨)
   - ✅ `ossrh-staging-api.central.sonatype.com` (새 API)

2. **Credential 이름 변경:**
   - ❌ `ossrhUsername`, `ossrhPassword`
   - ✅ `centralPortalUsername`, `centralPortalPassword`

3. **OSSRH Staging API 사용:**
   - 기존 Gradle 설정과 호환되는 API
   - 새로운 Central Portal 백엔드 사용
   - 마이그레이션이 쉬움!

---

## 6단계: GitHub Actions 업데이트 (2025년 방식)

GitHub Actions 워크플로우의 시크릿 이름도 업데이트해야 합니다.

### 필요한 GitHub Secrets

GitHub 저장소 Settings → Secrets and variables → Actions에서 다음 시크릿 추가:

#### Maven Central Publishing

| Secret 이름 | 값 | 설명 |
|------------|-----|-----|
| `CENTRAL_PORTAL_USERNAME` | `AbCdEfGh` | Central Portal 토큰 사용자명 |
| `CENTRAL_PORTAL_PASSWORD` | `very-long-token` | Central Portal 토큰 비밀번호 |

또는 하위 호환성을 위해 기존 이름 사용 가능:

| Secret 이름 | 값 | 설명 |
|------------|-----|-----|
| `OSSRH_USERNAME` | `AbCdEfGh` | Central Portal 토큰 사용자명 (구 이름) |
| `OSSRH_PASSWORD` | `very-long-token` | Central Portal 토큰 비밀번호 (구 이름) |

#### GPG Signing (릴리스용)

| Secret 이름 | 값 | 설명 |
|------------|-----|-----|
| `GPG_PRIVATE_KEY` | `-----BEGIN PGP...` | GPG 개인키 (전체) |
| `GPG_PASSPHRASE` | `your-passphrase` | GPG 키 비밀번호 |
| `GPG_KEY_ID` | `ABCD1234EFGH5678` | GPG 키 ID |

### GitHub Secrets 추가 방법

1. **GitHub 저장소 접속**
   ```
   https://github.com/yourusername/kgit
   ```

2. **Settings 탭 클릭**

3. **왼쪽 메뉴:** Secrets and variables → Actions

4. **"New repository secret" 클릭**

5. **각 시크릿 추가:**
   - Name: 시크릿 이름 입력
   - Secret: 값 입력 (복사 붙여넣기)
   - "Add secret" 클릭

6. **5개 시크릿 모두 추가:**
   - CENTRAL_PORTAL_USERNAME (또는 OSSRH_USERNAME)
   - CENTRAL_PORTAL_PASSWORD (또는 OSSRH_PASSWORD)
   - GPG_PRIVATE_KEY
   - GPG_PASSPHRASE
   - GPG_KEY_ID

---

## 7단계: 배포 테스트

### SNAPSHOT 배포 (로컬 테스트)

```bash
# 빌드
./gradlew clean build

# Maven Local에 배포 (테스트)
./gradlew publishToMavenLocal

# 확인
ls ~/.m2/repository/kr/jmo/kgit/kgit-api/0.1.0-SNAPSHOT/
```

**예상 파일:**
- `kgit-api-0.1.0-SNAPSHOT.jar`
- `kgit-api-0.1.0-SNAPSHOT-sources.jar`
- `kgit-api-0.1.0-SNAPSHOT-javadoc.jar`
- `kgit-api-0.1.0-SNAPSHOT.pom`

### SNAPSHOT 배포 (Central Portal)

```bash
# Gradle properties 확인
cat ~/.gradle/gradle.properties

# Central Portal에 배포
./gradlew publishAllPublicationsToCentralRepository
```

**성공 메시지:**
```
BUILD SUCCESSFUL
Publishing to repository 'central' with URL 'https://ossrh-staging-api.central.sonatype.com/...'
```

### 배포 확인

1. **Central Portal 로그인**
   - https://central.sonatype.com/publishing/deployments

2. **Deployments 페이지에서 확인**
   - 방금 업로드한 버전 확인
   - 상태: "PENDING" 또는 "VALIDATED"

3. **SNAPSHOT은 자동으로 배포됨**
   - 검증 후 자동으로 Maven Central에 동기화
   - 약 5-10분 소요

4. **SNAPSHOT 저장소에서 확인:**
   ```
   https://ossrh-staging-api.central.sonatype.com/content/repositories/snapshots/kr/jmo/kgit/
   ```

---

## 8단계: 릴리스 배포

### 릴리스 준비

1. **버전 업데이트 (SNAPSHOT 제거)**

   `build.gradle.kts` 수정:
   ```kotlin
   version = "0.1.0"  // -SNAPSHOT 제거
   ```

2. **CHANGELOG.md 업데이트**
   ```bash
   nano CHANGELOG.md
   # 릴리스 노트 작성
   ```

3. **커밋**
   ```bash
   git add build.gradle.kts CHANGELOG.md
   git commit -m "Prepare release 0.1.0"
   git push
   ```

### 태그로 릴리스 (자동 배포)

```bash
# 태그 생성
git tag v0.1.0

# 태그 푸시 → GitHub Actions가 자동 배포
git push origin v0.1.0
```

**GitHub Actions가 자동으로:**
1. ✅ 빌드 및 테스트
2. ✅ GPG 서명
3. ✅ Central Portal에 업로드
4. ✅ GitHub Release 생성

### 릴리스 완료 (Central Portal에서)

1. **https://central.sonatype.com/publishing/deployments** 접속

2. **업로드된 deployment 확인**
   - Component: `kr.jmo.kgit:kgit-api:0.1.0`
   - 상태: "VALIDATED" 또는 "PENDING"

3. **검증 확인**
   - ✅ POM 메타데이터 완전
   - ✅ Sources JAR 포함
   - ✅ Javadoc JAR 포함
   - ✅ GPG 서명 유효
   - ✅ 네임스페이스 소유권 확인됨

4. **"Publish" 버튼 클릭**
   - 이 작업은 되돌릴 수 없습니다!
   - 약 15분 후 Maven Central에 동기화

5. **문제 발생 시 "Drop" 클릭**
   - Deployment 삭제
   - 수정 후 다시 시도 가능

### Maven Central 확인

```bash
# 15-30분 후
https://central.sonatype.com/artifact/kr.jmo.kgit/kgit-api/0.1.0
```

또는

```bash
https://search.maven.org/search?q=g:kr.jmo.kgit
```

### 릴리스 후 작업

1. **다음 SNAPSHOT 버전으로 변경**

   `build.gradle.kts`:
   ```kotlin
   version = "0.2.0-SNAPSHOT"
   ```

2. **커밋 및 푸시**
   ```bash
   git add build.gradle.kts
   git commit -m "Bump version to 0.2.0-SNAPSHOT"
   git push
   ```

---

## 요약: 필요한 모든 키/토큰

### 1. Central Portal 계정
- **계정:** https://central.sonatype.com
- **토큰:** Account 페이지에서 "Generate User Token"

### 2. Central Portal 토큰
```properties
# ~/.gradle/gradle.properties
centralPortalUsername=AbCdEfGh
centralPortalPassword=very-long-token-here
```

### 3. GPG 키
```properties
# ~/.gradle/gradle.properties
signing.gnupg.keyName=ABCD1234EFGH5678
signing.gnupg.passphrase=your-passphrase
```

### 4. GitHub Secrets (5개)
- `CENTRAL_PORTAL_USERNAME` (또는 `OSSRH_USERNAME`)
- `CENTRAL_PORTAL_PASSWORD` (또는 `OSSRH_PASSWORD`)
- `GPG_PRIVATE_KEY`
- `GPG_PASSPHRASE`
- `GPG_KEY_ID`

---

## 트러블슈팅

### 401 Unauthorized

**문제:** 인증 실패

**해결:**
```bash
# 토큰 확인
cat ~/.gradle/gradle.properties

# Central Portal에서 새 토큰 재생성
# https://central.sonatype.com/account
```

### GPG 서명 실패

**문제:** `gpg: signing failed: No secret key`

**해결:**
```bash
# 키 확인
gpg --list-secret-keys --keyid-format=long

# gradle.properties 확인
cat ~/.gradle/gradle.properties

# 키 ID가 정확한지 확인
```

### Namespace 권한 없음

**문제:** `Namespace kr.jmo.kgit is not verified`

**해결:**
1. https://central.sonatype.com/publishing/namespaces 접속
2. Namespace 상태 확인
3. "Verified" 상태가 아니면 검증 프로세스 완료 필요

### Deployment 검증 실패

**문제:** Central Portal에서 "FAILED" 상태

**확인 사항:**
- ✅ POM 완전성 (name, description, url, licenses, developers, scm)
- ✅ Sources JAR 존재
- ✅ Javadoc JAR 존재
- ✅ GPG 서명 유효
- ✅ 모든 아티팩트 서명됨

### GitHub Actions 실패

**문제:** 워크플로우가 실패

**확인:**
```bash
# Secrets 확인
# GitHub → Settings → Secrets → Actions

# 5개 모두 존재하는지 확인:
# - CENTRAL_PORTAL_USERNAME (또는 OSSRH_USERNAME)
# - CENTRAL_PORTAL_PASSWORD (또는 OSSRH_PASSWORD)
# - GPG_PRIVATE_KEY
# - GPG_PASSPHRASE
# - GPG_KEY_ID
```

---

## 2025년 주요 변경사항 요약

| 항목 | 구버전 (OSSRH) | 신버전 (Central Portal) |
|-----|---------------|----------------------|
| **웹사이트** | issues.sonatype.org | central.sonatype.com |
| **계정** | JIRA 계정 | Google/GitHub 소셜 로그인 |
| **URL** | s01.oss.sonatype.org | ossrh-staging-api.central.sonatype.com |
| **토큰** | JIRA 비밀번호 | Central Portal User Token |
| **배포** | Nexus Staging | Central Portal Deployments |
| **검증** | JIRA 티켓 | 셀프서비스 Namespace 검증 |
| **종료일** | 2025년 6월 30일 | - |

---

## 참고 링크

- **Central Portal:** https://central.sonatype.com
- **문서:** https://central.sonatype.org/
- **Namespace 등록:** https://central.sonatype.org/register/central-portal/
- **배포 가이드:** https://central.sonatype.org/publish/publish-portal-gradle/
- **OSSRH 종료 안내:** https://central.sonatype.org/pages/ossrh-eol/
- **마이그레이션 가이드:** https://www.endoflineblog.com/migrate-maven-central-publishing-to-central-portal-for-a-gradle-project

---

## 다음 단계

1. ✅ Central Portal 계정 생성
2. ✅ Namespace 등록 및 검증
3. ✅ GPG 키 생성 및 키서버 업로드
4. ✅ Central Portal 토큰 생성
5. ✅ 로컬 설정 (`~/.gradle/gradle.properties`)
6. ✅ GitHub Secrets 설정
7. ✅ SNAPSHOT 배포 테스트
8. ✅ 릴리스 배포

**이제 준비가 완료되었습니다! 🚀**

<function_calls>
<invoke name="Read">
<parameter name="file_path">/Users/jmo/Projects/kgit/build.gradle.kts