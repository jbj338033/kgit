# Maven Central 배포를 위한 키/토큰 가이드 (2025년 한국어판)

이 문서는 kgit 프로젝트를 Maven Central에 배포하기 위해 필요한 모든 키와 토큰을 얻는 방법을 설명합니다.

## 📋 필요한 것들 (체크리스트)

- [ ] Central Portal 계정
- [ ] Namespace 등록 및 검증
- [ ] GPG 키 생성
- [ ] Central Portal 토큰 생성
- [ ] GitHub Secrets 설정

---

## 1️⃣ Central Portal 계정 생성 (5분)

### 단계별 가이드

1. **https://central.sonatype.com 접속**

2. **"Sign In" 버튼 클릭**

3. **계정 생성 방법 선택 (추천: 소셜 로그인)**
   - ✅ **Sign in with Google** (가장 쉬움)
   - ✅ **Sign in with GitHub** (개발자 추천)
   - 또는 "Create an account" 클릭하여 직접 생성

4. **이메일 인증**
   - 가입 시 입력한 이메일로 인증 링크 발송
   - 이메일에서 "Verify Email" 클릭

5. **완료!**
   - 로그인 성공하면 Central Portal 대시보드 표시

### ⚠️ 주의사항

- 유효한 이메일 주소 필수 (인증에 사용)
- 사용자명은 변경 불가
- 소셜 로그인 권장 (비밀번호 관리 불필요)

---

## 2️⃣ Namespace 등록 (10-30분)

Namespace = Maven groupId (예: `kr.jmo.kgit`, `io.github.yourusername`)

### A. GitHub 기반 Namespace (가장 쉬움) ⭐ 추천

**장점:**
- ✅ 즉시 검증 가능
- ✅ DNS 설정 불필요
- ✅ 도메인 소유 불필요

**단계:**

1. **Central Portal 로그인**
   - https://central.sonatype.com/publishing/namespaces

2. **"Add Namespace" 클릭**

3. **Namespace 입력:**
   ```
   io.github.yourusername
   ```
   예: `io.github.jmoutte`

4. **GitHub 연동 검증**
   - "Verify via GitHub" 선택
   - GitHub 계정 연동
   - 자동으로 검증 완료!

5. **완료!**
   - 상태: "Verified" ✅
   - 즉시 사용 가능

### B. 도메인 기반 Namespace (도메인 소유 시)

**예시:** `kr.jmo.kgit`, `com.example.project`

**단계:**

1. **Central Portal에서 "Add Namespace" 클릭**

2. **Namespace 입력:**
   ```
   kr.jmo.kgit
   ```

3. **검증 방법 선택:**

   **옵션 1: DNS TXT 레코드 (권장)**
   ```
   _central-publishing-verification.jmo.kr TXT "verification-code-here"
   ```

   **옵션 2: 웹 파일 업로드**
   ```
   https://jmo.kr/.well-known/central-publishing-verification.txt
   ```

4. **검증 코드 설정**
   - Central Portal에서 제공하는 검증 코드 복사
   - DNS 또는 웹 파일에 추가

5. **"Verify" 버튼 클릭**
   - DNS 전파 대기 (1-2시간)
   - 검증 완료 후 "Verified" 상태로 변경

6. **이메일 확인**
   - 검증 완료 시 이메일 알림

---

## 3️⃣ GPG 키 생성 (10분)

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

**대화형 설정:**

```
Please select what kind of key you want:
   (1) RSA and RSA (default)
→ 1 [Enter]

What keysize do you want?
→ 4096 [Enter]

Please specify how long the key should be valid.
→ 0 [Enter]  # 만료 없음

Is this correct?
→ y [Enter]

Real name:
→ JMO [Enter]

Email address:
→ jmo@example.com [Enter]  # Central Portal 이메일과 동일 권장

Comment:
→ [Enter]  # 생략 가능

Change (N)ame, (C)omment, (E)mail or (O)kay/(Q)uit?
→ O [Enter]

Enter passphrase:
→ [강력한 비밀번호 입력]  ⚠️ 반드시 기억하세요!

Repeat passphrase:
→ [동일한 비밀번호 재입력]
```

**생성 완료 메시지:**
```
gpg: key ABCD1234EFGH5678 marked as ultimately trusted
gpg: revocation certificate stored as '...'
public and secret key created and signed.
```

### GPG 키 확인

```bash
gpg --list-secret-keys --keyid-format=long
```

**출력 예시:**
```
/Users/jmo/.gnupg/pubring.kbx
---------------------------------
sec   rsa4096/ABCD1234EFGH5678 2025-01-18 [SC]
      1234567890ABCDEF1234567890ABCDEF12345678
uid                 [ultimate] JMO <jmo@example.com>
ssb   rsa4096/5678IJKL9012MNOP 2025-01-18 [E]
```

**중요 정보:**
- **키 ID (짧은 형식):** `ABCD1234EFGH5678`
- **키 지문 (긴 형식):** `1234567890ABCDEF1234567890ABCDEF12345678`

### Private Key 내보내기

```bash
# 실제 키 ID로 교체
gpg --armor --export-secret-keys ABCD1234EFGH5678
```

**출력 (전체 복사):**
```
-----BEGIN PGP PRIVATE KEY BLOCK-----

lQdGBGabc...
[매우 긴 암호화된 텍스트]
...
=abcd
-----END PGP PRIVATE KEY BLOCK-----
```

⚠️ **이 내용을 안전하게 보관하세요!** (나중에 GitHub Secrets에 입력)

### 공개 키를 키서버에 업로드

```bash
gpg --keyserver keyserver.ubuntu.com --send-keys ABCD1234EFGH5678
```

**검증:**
```bash
# 몇 분 후 확인
gpg --keyserver keyserver.ubuntu.com --search-keys jmo@example.com
```

### 정리: GPG 관련 정보

| 항목 | 값 | 어디에 사용 |
|------|-----|------------|
| GPG_KEY_ID | `ABCD1234EFGH5678` | GitHub Secret, gradle.properties |
| GPG_PASSPHRASE | `your-passphrase` | GitHub Secret, gradle.properties |
| GPG_PRIVATE_KEY | `-----BEGIN PGP...` | GitHub Secret만 |

---

## 4️⃣ Central Portal 토큰 생성 (1분)

### 토큰 생성

1. **https://central.sonatype.com/account 접속**

2. **"Generate User Token" 버튼 클릭**

3. **토큰 생성됨!** (⚠️ 한 번만 표시됨)

**생성된 토큰 형식:**
```
Username: AbCdEfGh
Password: a1b2c3d4e5f6g7h8i9j0k1l2m3n4o5p6q7r8s9t0
```

⚠️ **즉시 복사하세요!** 다시 볼 수 없습니다.

### 로컬 설정 파일에 저장

```bash
# 파일 생성/수정
nano ~/.gradle/gradle.properties
```

**내용 추가:**
```properties
# Central Portal credentials
centralPortalUsername=AbCdEfGh
centralPortalPassword=a1b2c3d4e5f6g7h8i9j0k1l2m3n4o5p6q7r8s9t0

# GPG signing
signing.gnupg.keyName=ABCD1234EFGH5678
signing.gnupg.passphrase=your-gpg-passphrase
```

**⚠️ 이 파일을 절대 Git에 커밋하지 마세요!**

**파일 권한 설정 (보안):**
```bash
chmod 600 ~/.gradle/gradle.properties
```

---

## 5️⃣ GitHub Secrets 설정 (5분)

### GitHub 저장소 설정

1. **저장소 접속**
   ```
   https://github.com/yourusername/kgit
   ```

2. **Settings 탭 클릭**

3. **왼쪽 메뉴:** Secrets and variables → Actions

4. **"New repository secret" 버튼 클릭**

### 5개 시크릿 추가

#### Secret 1: CENTRAL_PORTAL_USERNAME

- **Name:** `CENTRAL_PORTAL_USERNAME`
- **Secret:** `AbCdEfGh` (Central Portal 토큰 사용자명)
- "Add secret" 클릭

#### Secret 2: CENTRAL_PORTAL_PASSWORD

- **Name:** `CENTRAL_PORTAL_PASSWORD`
- **Secret:** `a1b2c3d4...` (Central Portal 토큰 비밀번호)
- "Add secret" 클릭

#### Secret 3: GPG_PRIVATE_KEY

- **Name:** `GPG_PRIVATE_KEY`
- **Secret:** (아래 전체 복사)
```
-----BEGIN PGP PRIVATE KEY BLOCK-----

lQdGBGabc...
[전체 내용]
...
-----END PGP PRIVATE KEY BLOCK-----
```
- "Add secret" 클릭

⚠️ **주의:** `-----BEGIN`부터 `-----END-----`까지 전체 복사!

#### Secret 4: GPG_PASSPHRASE

- **Name:** `GPG_PASSPHRASE`
- **Secret:** `your-gpg-passphrase` (GPG 키 생성 시 입력한 비밀번호)
- "Add secret" 클릭

#### Secret 5: GPG_KEY_ID

- **Name:** `GPG_KEY_ID`
- **Secret:** `ABCD1234EFGH5678` (GPG 키 ID 짧은 형식)
- "Add secret" 클릭

### 완료 확인

**Secrets 목록에 5개 표시:**
- ✅ CENTRAL_PORTAL_USERNAME
- ✅ CENTRAL_PORTAL_PASSWORD
- ✅ GPG_PRIVATE_KEY
- ✅ GPG_PASSPHRASE
- ✅ GPG_KEY_ID

---

## 📝 요약: 모든 정보 정리

### Central Portal

| 항목 | 값 예시 | 어디에 |
|------|---------|--------|
| 계정 | jmo@example.com | Central Portal 로그인 |
| Namespace | io.github.jmoutte | build.gradle.kts (groupId) |
| Token Username | AbCdEfGh | ~/.gradle/gradle.properties, GitHub Secret |
| Token Password | a1b2c3d4... | ~/.gradle/gradle.properties, GitHub Secret |

### GPG

| 항목 | 값 예시 | 어디에 |
|------|---------|--------|
| Key ID | ABCD1234EFGH5678 | ~/.gradle/gradle.properties, GitHub Secret |
| Passphrase | your-passphrase | ~/.gradle/gradle.properties, GitHub Secret |
| Private Key | -----BEGIN PGP... | GitHub Secret만 |

### GitHub Secrets (5개)

```
CENTRAL_PORTAL_USERNAME = AbCdEfGh
CENTRAL_PORTAL_PASSWORD = a1b2c3d4e5f6...
GPG_PRIVATE_KEY         = -----BEGIN PGP PRIVATE KEY BLOCK-----...
GPG_PASSPHRASE          = your-passphrase
GPG_KEY_ID              = ABCD1234EFGH5678
```

### ~/.gradle/gradle.properties

```properties
centralPortalUsername=AbCdEfGh
centralPortalPassword=a1b2c3d4e5f6g7h8i9j0k1l2m3n4o5p6q7r8s9t0
signing.gnupg.keyName=ABCD1234EFGH5678
signing.gnupg.passphrase=your-gpg-passphrase
```

---

## 🧪 테스트

### 로컬 빌드 테스트

```bash
./gradlew clean build
```

**예상 결과:**
```
BUILD SUCCESSFUL
```

### Maven Local 배포 테스트

```bash
./gradlew publishToMavenLocal
```

**확인:**
```bash
ls ~/.m2/repository/kr/jmo/kgit/kgit-api/0.1.0-SNAPSHOT/
```

**예상 파일:**
- kgit-api-0.1.0-SNAPSHOT.jar
- kgit-api-0.1.0-SNAPSHOT-sources.jar
- kgit-api-0.1.0-SNAPSHOT-javadoc.jar
- kgit-api-0.1.0-SNAPSHOT.pom

### Central Portal 배포 테스트

```bash
./gradlew publishAllPublicationsToCentralRepository
```

**성공 메시지:**
```
Publishing to repository 'central' with URL 'https://ossrh-staging-api.central.sonatype.com/...'
BUILD SUCCESSFUL
```

**확인:**
1. https://central.sonatype.com/publishing/deployments 접속
2. 방금 업로드한 deployment 확인
3. 상태: "VALIDATED" 또는 "PENDING"

---

## 🔧 트러블슈팅

### GPG 키를 찾을 수 없음

**문제:**
```
gpg: signing failed: No secret key
```

**해결:**
```bash
# 키 확인
gpg --list-secret-keys --keyid-format=long

# gradle.properties 확인
cat ~/.gradle/gradle.properties

# 키 ID가 정확한지 확인
```

### 401 Unauthorized

**문제:**
```
Received status code 401 from server: Unauthorized
```

**해결:**
```bash
# 토큰 확인
cat ~/.gradle/gradle.properties

# Central Portal에서 새 토큰 재생성
# https://central.sonatype.com/account → Generate User Token
```

### Namespace not verified

**문제:**
```
Namespace kr.jmo.kgit is not verified
```

**해결:**
1. https://central.sonatype.com/publishing/namespaces 접속
2. Namespace 상태 확인
3. "Verified" 아니면 검증 프로세스 완료 필요

### GPG 패스프레이즈 묻는 팝업

**문제:** 터미널에서 GPG 패스프레이즈 입력 요구

**해결 (캐시 사용):**
```bash
# GPG Agent 설정
echo "use-agent" >> ~/.gnupg/gpg.conf
echo "pinentry-mode loopback" >> ~/.gnupg/gpg.conf

# 또는 gradle.properties에 패스프레이즈 추가
signing.gnupg.passphrase=your-passphrase
```

### GitHub Actions 실패

**문제:** 워크플로우 실패

**체크리스트:**
- [ ] 5개 Secret 모두 설정됨
- [ ] Secret 이름 정확함 (대소문자 구분)
- [ ] GPG_PRIVATE_KEY에 전체 블록 포함 (BEGIN~END)
- [ ] Token이 만료되지 않음

---

## 📚 참고 링크

- **Central Portal:** https://central.sonatype.com
- **문서 (영문):** https://central.sonatype.org/
- **Namespace 등록:** https://central.sonatype.org/register/central-portal/
- **GPG 가이드:** https://central.sonatype.org/publish/requirements/gpg/
- **전체 배포 가이드:** [PUBLISHING-2025.md](./PUBLISHING-2025.md)

---

## ✅ 완료 체크리스트

설정이 모두 완료되었는지 확인:

- [ ] Central Portal 계정 생성 완료
- [ ] Namespace 등록 및 "Verified" 상태 확인
- [ ] GPG 키 생성 완료
- [ ] GPG 공개 키 키서버에 업로드 완료
- [ ] Central Portal 토큰 생성 완료
- [ ] ~/.gradle/gradle.properties 파일 작성 완료
- [ ] GitHub 5개 Secret 모두 설정 완료
- [ ] `./gradlew publishToMavenLocal` 테스트 성공
- [ ] (선택) `./gradlew publishAllPublicationsToCentralRepository` 테스트 성공

**모두 완료하셨다면 이제 Maven Central에 배포할 준비가 끝났습니다! 🎉**
