# wcps-api

웹 공통 플랫폼(WCPS)의 백엔드 API 서버입니다.
이 문서만 순서대로 따라 하면 **처음 PC를 받은 개발자도 로컬에서 서버를 띄울 수 있도록** 작성했습니다.

> ⏱ 예상 소요 시간: 약 30~60분 (설치 파일 다운로드 시간 제외)

---

## 목차

1. [프로젝트 개요](#1-프로젝트-개요)
2. [필수 프로그램 설치](#2-필수-프로그램-설치)
3. [소스 내려받기](#3-소스-내려받기)
4. [데이터베이스 준비 (MariaDB)](#4-데이터베이스-준비-mariadb)
5. [환경변수 설정](#5-환경변수-설정)
6. [빌드와 테스트](#6-빌드와-테스트)
7. [서버 실행과 동작 확인](#7-서버-실행과-동작-확인)
8. [IDE(IntelliJ) 설정](#8-ideintellij-설정)
9. [개발 편의 기능 (Swagger, SQL 로그)](#9-개발-편의-기능-swagger-sql-로그)
10. [설정값 암호화 (Jasypt)](#10-설정값-암호화-jasypt)
11. [폐쇄망(사내 Nexus) 환경 설정](#11-폐쇄망사내-nexus-환경-설정)
12. [프로젝트 구조와 코딩 규칙](#12-프로젝트-구조와-코딩-규칙)
13. [자주 발생하는 문제 (Troubleshooting)](#13-자주-발생하는-문제-troubleshooting)
14. [global 패키지 점검 결과](#14-global-패키지-점검-결과-2026-12-29)

---

## 1. 프로젝트 개요

| 항목 | 값 |
|---|---|
| Java | 21 (LTS) |
| Spring Boot | 3.5.16 |
| 빌드 도구 | Maven 3.9.12 (프로젝트에 포함된 **Maven Wrapper** `mvnw` 사용) |
| 데이터 접근 | MyBatis 3.0.5 (`#{}` 바인딩만 사용) |
| DB | **local: H2 인메모리**(설치 불필요) / **dev·prod: MariaDB 10.11** |
| 기본 패키지 | `com.ruda.wcp` |
| 포트 / context-path | `8282` / `/wcps` (예: `http://localhost:8282/wcps/api/...`) |
| Profile | `dev`(WcpApplication 직접 실행 시 기본값) / `local`(H2, `SPRING_PROFILES_ACTIVE=local` 명시) / `prod` |

주요 라이브러리와 용도는 `pom.xml`의 각 의존성 위 주석에 정리되어 있습니다.

---

## 2. 필수 프로그램 설치

아래 프로그램을 **순서대로** 설치합니다. 이미 설치되어 있다면 버전만 확인하고 넘어가세요.

### 2-1. JDK 21

1. Amazon Corretto 21(또는 사내 표준 JDK 21)을 설치합니다.
2. 환경변수를 설정합니다. (Windows 검색 → "시스템 환경 변수 편집" → [환경 변수])
   - `JAVA_HOME` = JDK 설치 경로 (예: `C:\tools\java\jdk21`)
   - `Path`에 `%JAVA_HOME%\bin` 추가
3. **새 명령 프롬프트(cmd)** 를 열어 확인합니다.

```bat
java -version
```

```text
openjdk version "21.x.x" ...   ← 21 이 보이면 성공
```

> ⚠️ 환경변수를 바꾼 뒤에는 **열려 있던 cmd / IDE를 모두 닫았다가 다시 열어야** 반영됩니다.

### 2-2. Git

1. Git for Windows를 설치합니다.
2. 줄바꿈 설정을 한 번만 해 둡니다. (`mvnw` 스크립트가 깨지는 것을 방지)

```bat
git --version
git config --global core.autocrlf true
```

### 2-3. MariaDB 10.11 (선택)

> 💡 **local profile 은 H2 인메모리 DB를 사용하므로 MariaDB 없이도 바로 실행됩니다.**
> 개발 PC에서 MariaDB로 직접 테스트해야 할 때만 설치하세요.

1. MariaDB 10.11 설치 시 다음을 확인합니다.
   - root 비밀번호: 본인만 아는 값으로 설정 (문서/소스에 적지 마세요)
   - **UTF-8 을 기본 문자셋으로 사용** 옵션 체크
   - 포트: `3306`
2. 설치 후 실행 여부를 확인합니다.

```bat
netstat -ano | findstr :3306
```

`LISTENING` 이 보이면 정상입니다.

### 2-4. Maven (선택)

**설치하지 않아도 됩니다.** 프로젝트의 `mvnw.cmd`가 정해진 버전(3.9.12)을 자동으로 내려받아 사용합니다.
이 문서의 모든 명령은 `mvnw.cmd` 기준입니다.

---

## 3. 소스 내려받기

```bat
cd C:\web-dev
git clone <저장소 URL> wcps
cd wcps\wcps-api
```

이후 명령은 모두 **`wcps-api` 폴더에서** 실행합니다.

---

## 4. 데이터베이스 준비 (MariaDB)

> 💡 **local 실행만 할 때는 이 장을 건너뛰고 [6장](#6-빌드와-테스트)으로 가세요.** (H2 자동 사용)
> 이 장은 dev 서버 구성이나, PC에서 MariaDB로 dev profile 을 테스트할 때 필요합니다.

### 4-0. Profile 별 DB

| Profile | DB | 설정 파일 | 스키마/데이터 |
|---|---|---|---|
| `local` (기본값) | H2 인메모리 (MariaDB 호환 모드) | `application-local.yml` | 기동 시 `db/local/h2_crt_schema.sql`(최종 스키마, V001 해석 생성본), `db/local/h2_crt_data.sql`(최종 데이터), 화면 예제 데이터(`database/seed/U20261115_*.sql`) 자동 실행. 서버 종료 시 초기화 |
| `dev` | MariaDB | `application-dev.yml` | `database/migration/` 스크립트로 수동 반영 |
| `prod` | MariaDB | `application-prod.yml` | `database/migration/` 스크립트로 수동 반영 |

애플리케이션(dev/prod)은 `wcp` 데이터베이스에 `wcp_app` 계정으로 접속합니다.

### 4-1. root 로 접속

```bat
mysql -u root -p
```

### 4-2. DB와 계정 생성

`<비밀번호>` 부분은 **본인이 정한 로컬 비밀번호**로 바꿔서 실행합니다.

```sql
CREATE DATABASE IF NOT EXISTS wcp
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'wcp_app'@'localhost' IDENTIFIED BY '<비밀번호>';

-- 애플리케이션 계정은 데이터 조작 권한만 부여 (DDL 권한 없음)
GRANT SELECT, INSERT, UPDATE, DELETE, EXECUTE ON wcp.* TO 'wcp_app'@'localhost';
FLUSH PRIVILEGES;
```

### 4-3. 접속 확인

```bat
mysql -u wcp_app -p wcp -e "SELECT 1;"
```

`1` 이 출력되면 성공입니다.

> 📌 테이블 생성 스크립트(DDL)는 저장소 루트의 `database/migration/`, 초기 데이터는 `database/seed/`에서 관리합니다.
> DDL은 `wcp_app`이 아닌 **관리자 계정으로** 실행합니다.

### 4-4. 데이터 패치 실행

이 스크립트는 `dev` MariaDB 전용입니다. `local`은 기존 H2 자동 초기화를 사용하므로 실행하지 않습니다.
`SPRING_PROFILES_ACTIVE=dev`와 `WCP_DB_URL`, `WCP_DB_USERNAME`, `WCP_DB_PASSWORD`를 현재 PowerShell 프로세스에 설정한 뒤 실행합니다.
로컬 `mariadb` 또는 `mysql` 클라이언트가 없으면 Docker의 `mariadb:10.11` 클라이언트를 자동으로 사용합니다.

```powershell
# 접속 대상과 실행 방식만 확인
..\database\apply-patch.ps1 -Patch CHANGEDDL_2026-11.sql

# 실제 반영
..\database\apply-patch.ps1 -Patch CHANGEDDL_2026-11.sql -Apply
```

비밀번호는 명령행 인자로 전달하지 않으며 실행 종료 후 프로세스의 `MYSQL_PWD` 값을 복원합니다.
실행 가능한 파일은 저장소의 `database/seed/*.sql`로 제한됩니다.

---

## 5. 환경변수 설정

비밀번호 같은 민감 정보는 **소스(`application.yml`)에 적지 않고 환경변수로 주입**합니다. (KISA 시큐어코딩: 하드코딩 금지)

> 💡 **local profile 은 환경변수 없이 실행됩니다.** 아래 DB 환경변수는 dev / prod 에서만 필요합니다.

### 5-1. 사용하는 환경변수

| 환경변수 | local | dev / prod | 설명 |
|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | 생략 (기본 `local`) | ✅ `dev` 또는 `prod` | 실행 profile |
| `WCP_DB_URL` | 불필요 | ✅ | 예: `jdbc:mariadb://localhost:3306/wcp` |
| `WCP_DB_USERNAME` | 불필요 | ✅ | 예: `wcp_app` |
| `WCP_DB_PASSWORD` | 불필요 | ✅ | DB 비밀번호 (`ENC(...)` 가능) |
| `WCP_JWT_SECRET` | 선택 (비우면 기동마다 무작위) | dev 선택 / **prod 필수** | JWT 서명 비밀키, 32바이트 이상 (`ENC(...)` 가능) → [5-3](#5-3-jwt-비밀키-wcp_jwt_secret) |
| `SERVER_PORT` | 선택 | 선택 | 서버 포트 (기본 `8282`) |
| `WCP_API_DOCS_ENABLED` | 기본 `true` | dev 기본 `true` / **prod 항상 꺼짐** | Swagger UI ([9장](#9-개발-편의-기능-swagger-sql-로그)) |
| `WCP_SQL_LOG` | 기본 `false` | dev 기본 `false` / **prod 항상 꺼짐** | SQL 로그 ([9장](#9-개발-편의-기능-swagger-sql-로그)) |
| `JASYPT_ENCRYPTOR_PASSWORD` | 불필요 | 조건부 | `ENC(...)` 값을 쓸 때만 ([10장](#10-설정값-암호화-jasypt)) |

> ✅ dev / prod 에서 `WCP_DB_URL`, `WCP_DB_USERNAME`, `WCP_DB_PASSWORD` 중 하나라도 빠지면
> `DB 접속 정보가 설정되지 않았습니다: [...]` 오류와 함께 **기동이 중단**됩니다. (`DataSourcePropertiesValidator`)

### 5-2. 설정 방법 (택 1)

**방법 A. 현재 cmd 창에서만 사용 (임시)**

```bat
set SPRING_PROFILES_ACTIVE=dev
set WCP_DB_URL=jdbc:mariadb://localhost:3306/wcp
set WCP_DB_USERNAME=wcp_app
set WCP_DB_PASSWORD=<비밀번호>
```

창을 닫으면 사라집니다.

**방법 B. 사용자 환경변수로 저장 (권장)**

```bat
setx WCP_DB_PASSWORD "<비밀번호>"
```

`setx` 후에는 **새 cmd 창을 열어야** 적용됩니다.

**방법 C. IntelliJ 실행 설정에 지정** → [8장](#8-ideintellij-설정) 참고

**방법 D. dev 전용 `.env.dev` + `run-dev.cmd` (dev 권장)**

```bat
copy .env.dev.example .env.dev
run-dev.cmd
```

- `.env.dev`(git 제외)에 `SPRING_PROFILES_ACTIVE=dev` 와 `WCP_DB_URL`·`WCP_DB_USERNAME`·`WCP_DB_PASSWORD` 를 적습니다. 양식은 `.env.dev.example` 입니다.
- `run-dev.cmd` 가 `.env.dev` 를 읽어 `SPRING_PROFILES_ACTIVE=dev` 로 실행합니다. (프로필은 항상 dev 로 고정)
- IntelliJ 는 실행 설정의 **Environment variables** 오른쪽 파일 아이콘으로 `.env.dev` 를 지정하면 같은 값으로 실행됩니다.
- 우선순위는 환경변수 > `.env.dev` > `application-dev.yml` 기본값입니다. `ENC(...)` 암호문도 쓸 수 있습니다(10장).
기동 직후 `DB connection OK` 로그가 보이면 정상이고, 실패하면 오류 코드별 확인 항목(1045 계정·비밀번호, 1044 DB 권한, 1049 DB 없음)이 함께 출력됩니다.

> ⚠️ 비밀번호를 `application.yml`, README, 메신저, 커밋 메시지에 절대 적지 마세요.
> 개인 설정이 필요하면 `src/main/resources/application-personal.yml`을 만들고 `SPRING_PROFILES_ACTIVE=local,personal`로 실행하세요.
> 이 파일은 `.gitignore`에 등록되어 커밋되지 않습니다. (`application-local.yml`은 **팀 공용 파일**이므로 개인 값 금지)

### 5-3. JWT 비밀키 (`WCP_JWT_SECRET`)

기동 로그에 아래 경고가 보이면 비밀키가 설정되지 않은 상태입니다.

```
WARN  c.r.w.g.security.JwtTokenProvider : [JWT] 비밀키가 설정되지 않아 기동용 무작위 키를 사용합니다. 재기동하면 로그인이 해제됩니다.
```

| 구분 | 동작 |
|---|---|
| local / dev (키 없음) | 기동할 때마다 무작위 키를 만들어 사용합니다. **오류가 아니라 경고**이며, 재기동하면 발급된 토큰이 모두 무효가 되어 로그인이 풀립니다. |
| prod (키 없음) | `JWT 비밀키(WCP_JWT_SECRET)가 설정되지 않았습니다.` 오류로 **기동이 중단**됩니다. |
| 키 32바이트 미만 | `JWT 비밀키는 32바이트 이상이어야 합니다.` 오류로 기동이 중단됩니다. |

**해결: 고정 키 설정** (로그인 유지, 경고 제거)

1. 키를 생성합니다. (32바이트 이상)

   ```bash
   openssl rand -base64 48
   ```

   `openssl` 이 없으면 `python -c "import secrets; print(secrets.token_urlsafe(48))"` 를 사용합니다.

2. 5-2 의 방법 중 하나로 `WCP_JWT_SECRET` 을 지정합니다.
   - **dev 권장**: `.env.dev` 에 `WCP_JWT_SECRET=<생성한 키>` 한 줄 추가 후 `run-dev.cmd` 로 실행
   - **IntelliJ**: 실행 설정 **Environment variables** 에 `WCP_JWT_SECRET=<생성한 키>`
   - **임시 cmd**: `set WCP_JWT_SECRET=<생성한 키>`

3. 서버를 재시작하고 위 경고가 사라졌는지 확인합니다. 이후 재기동해도 로그인이 유지됩니다.

> ⚠️ 실제 키 값을 소스·README·커밋·메신저에 적지 마세요. `.env.dev` 는 git 에 올리지 않습니다.
> 개발·운영 키는 서로 다르게 만들고, 운영은 환경변수 또는 `ENC(...)`(10장)로 주입합니다.
> 키를 바꾸면 그 시점에 모든 사용자의 로그인이 풀립니다.

---

## 6. 빌드와 테스트

### 6-1. 처음 빌드 (의존성 다운로드)

```bat
mvnw.cmd clean verify
```

- 처음 실행할 때는 Maven과 라이브러리를 내려받으므로 몇 분 걸릴 수 있습니다.
- 마지막에 `BUILD SUCCESS` 가 보이면 성공입니다.
- `clean verify` = 컴파일 + **테스트 실행** + jar 패키징

### 6-2. 자주 쓰는 명령

| 목적 | 명령 |
|---|---|
| 컴파일만 (빠른 확인) | `mvnw.cmd -q -DskipTests compile` |
| 전체 테스트 + 패키징 | `mvnw.cmd clean verify` |
| 특정 테스트 클래스만 | `mvnw.cmd test -Dtest=SecurityConfigTest` |
| 특정 테스트 메서드만 | `mvnw.cmd test -Dtest=SecurityConfigTest#healthIsPublic` |
| 의존성 트리 확인 | `mvnw.cmd dependency:tree` |

> ✅ 테스트는 local profile(H2)로 실행되므로 **MariaDB 없이도** 통과합니다.
>
> | 테스트 | 검증 내용 |
> |---|---|
> | `SecurityConfigTest` | 공개 경로 200, 미인증 401, CSRF 403 |
> | `ProfileConfigTest` | 기본 profile=local(H2 접속), prod=MariaDB 드라이버·Swagger/SQL로그 강제 비활성 |
> | `DataSourcePropertiesValidatorTest` | dev/prod DB 환경변수 누락 시 기동 중단 |
> | `MaskingUtilsTest` | 이름·전화번호·이메일 마스킹 |
> | `CommonCodeControllerTest` | 공통 응답 형식, 401/403(CSRF)/400(검증)/404(업무 오류), traceId |
> | `CommonCodeServiceTest` | 중복 등록·하위 코드 존재 시 삭제 거부, 등록자 설정 |
> | `CommonCodeMapperTest` | H2(MariaDB 모드)에서 SQL 실행: 검색·정렬·페이징·등록/수정/삭제, SQL 인젝션 문자열 바인딩 |
> ❌ 빌드가 실패해도 **테스트를 지우거나 `-DskipTests`로 우회해서 커밋하지 마세요.**

---

## 7. 서버 실행과 동작 확인

### 7-1. 실행

**local (기본, H2 사용 - 별도 설정 없음)**

```bat
mvnw.cmd spring-boot:run
```

**dev profile 로 실행 (MariaDB 필요, [4장](#4-데이터베이스-준비-mariadb)·[5장](#5-환경변수-설정) 완료 후)**

```bat
set SPRING_PROFILES_ACTIVE=dev
set WCP_DB_URL=jdbc:mariadb://localhost:3306/wcp
set WCP_DB_USERNAME=wcp_app
set WCP_DB_PASSWORD=<비밀번호>
mvnw.cmd spring-boot:run
```

**dev / prod 서버 배포 (실행 jar)**

```bat
mvnw.cmd clean verify
java -jar target\wcps-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

> ⚠️ 실행 jar 에는 **H2가 포함되지 않습니다**(운영 배포 보안). jar 는 dev / prod profile 로만 실행하세요.

아래 로그가 보이면 기동 완료입니다.

```text
2026-11-11 11:40:57.973  INFO 59432 --- [  restartedMain] c.r.wcp.WcpApplication : No active profile set, falling back to 1 default profile: "local"
2026-11-11 11:41:01.806  INFO 59432 --- [  restartedMain] c.r.wcp.WcpApplication : Started WcpApplication in 4.354 seconds
```

- 로그 시간은 `yyyy-MM-dd HH:mm:ss.SSS`(서버 시간대) 형식입니다. (`application.yml`의 `logging.pattern.dateformat`)
- `profile` 로그로 현재 어떤 profile(local/dev/prod)로 떴는지 꼭 확인하세요.

종료는 `Ctrl + C` 입니다.

### 7-2. 동작 확인

새 cmd 창을 열고 실행합니다. (또는 브라우저로 주소 접속)

```bat
curl http://localhost:8282/wcps/actuator/health
```

| 응답 | 의미 |
|---|---|
| `{"status":"UP"}` | ✅ 서버와 DB(local 은 H2) 모두 정상 |
| `{"status":"DOWN"}` (HTTP 503) | 서버는 떴지만 **DB 접속 실패** → [13장](#13-자주-발생하는-문제-troubleshooting) 확인 |
| 접속 불가 | 서버가 기동되지 않음 → 실행 로그의 `ERROR` 확인 |

### 7-3. 보안 정책 (현재 기본값)

`global/security/SecurityConfig.java`에 정의되어 있습니다.

| 경로 | 접근 |
|---|---|
| `/wcps/actuator/health`, `/wcps/actuator/info` | 누구나 접근 가능 |
| 그 외 모든 경로 | 인증 필요 → 미인증 시 **401** |

- 로그인 폼, HTTP Basic 인증은 꺼져 있습니다. (인증 방식 확정 후 JWT 필터 추가 예정)
- POST/PUT/DELETE 요청은 **CSRF 토큰**이 필요합니다. 서버가 `XSRF-TOKEN` 쿠키를 내려주면, 프런트는 같은 값을 `X-XSRF-TOKEN` 헤더에 담아 보냅니다.
- 따라서 지금 `/wcps/api/...` 를 호출하면 401이 나는 것이 **정상**입니다.
- 모든 URL 앞에 **context-path `/wcps`** 가 붙습니다(`application.yml`의 `server.servlet.context-path`). Nginx 경유 시 `http://localhost/wcps/api/...`

---

## 8. IDE(IntelliJ) 설정

### 8-1. 프로젝트 열기

1. IntelliJ → **File > Open** → `wcps-api` 폴더의 `pom.xml` 선택 → **Open as Project**
2. 오른쪽 Maven 탭에서 의존성 로딩이 끝날 때까지 기다립니다.

### 8-2. JDK 지정

**File > Project Structure > Project**
- SDK: **21**
- Language level: **21**

### 8-3. 인코딩 (한글 깨짐 방지)

**Settings > Editor > File Encodings**
- Global / Project Encoding: **UTF-8**
- Default encoding for properties files: **UTF-8**

### 8-4. Lombok

1. **Settings > Plugins** 에서 `Lombok` 플러그인이 활성화되어 있는지 확인합니다. (최신 IntelliJ는 기본 포함)
2. **Settings > Build, Execution, Deployment > Compiler > Annotation Processors**
   - ✅ **Enable annotation processing** 체크

### 8-5. 실행 설정 (환경변수 지정)

1. `src/main/java/com/ruda/wcp/WcpApplication.java` 를 열고 `main` 옆 ▶ 클릭 → 한 번 실행 (local/H2 로 바로 기동)
2. 상단 실행 구성 → **Edit Configurations...**
3. **Environment variables** 에 입력:

- **local**: 입력할 것 없음 (그대로 실행)
- **dev 테스트**:

```text
SPRING_PROFILES_ACTIVE=dev;WCP_DB_URL=jdbc:mariadb://localhost:3306/wcp;WCP_DB_USERNAME=wcp_app;WCP_DB_PASSWORD=<비밀번호>
```

4. 다시 실행합니다.

> 💡 `spring-boot-devtools`가 포함되어 있어 코드 수정 후 **Build > Build Project (Ctrl+F9)** 를 하면 서버가 자동 재시작됩니다.

---

## 9. 개발 편의 기능 (Swagger, SQL 로그)

| 기능 | local | dev | prod |
|---|---|---|---|
| Swagger | 켜짐 (`WCP_API_DOCS_ENABLED=false`로 끔) | 켜짐 (`WCP_API_DOCS_ENABLED=false`로 끔) | **항상 꺼짐** |
| SQL 로그 | 꺼짐 (`WCP_SQL_LOG=true`로 켬) | 꺼짐 (`WCP_SQL_LOG=true`로 켬) | **항상 꺼짐** |

### 9-1. Swagger UI (API 문서)

- 문서 화면: `http://localhost:8282/wcps/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8282/wcps/v3/api-docs`

> ⚠️ 현재 보안 정책상 Swagger 경로도 **인증이 필요(401)** 합니다.
> 로컬에서 Swagger를 열려면 `SecurityConfig`의 공개 경로 조정이 필요하며, 이는 보안 설정 변경이므로 **PL 승인 후** 반영합니다.

### 9-2. SQL 로그 (SqlLoggingInterceptor)

```bat
set WCP_SQL_LOG=true
mvnw.cmd spring-boot:run
```

실행되는 SQL이 **바인딩 값이 채워진 형태**로 콘솔에 출력됩니다.

> ⚠️ 바인딩 값에 개인정보가 포함될 수 있으므로 **운영/스테이징 서버에서는 절대 켜지 마세요.**

---

## 10. 설정값 암호화 (Jasypt)

공유 서버(개발/운영)의 DB 비밀번호 등을 설정 파일에 넣어야 할 때는 평문 대신 **`ENC(암호문)`** 으로 저장합니다.

### 10-1. 동작 방식

```yaml
spring:
  datasource:
    password: ENC(암호화된문자열)
```

서버 기동 시 환경변수 `JASYPT_ENCRYPTOR_PASSWORD`(암호화 키)로 자동 복호화됩니다.
- 기본 알고리즘: `PBEWITHHMACSHA512ANDAES_256`
- 암호화 키는 **환경변수로만** 전달하고, 소스·설정 파일·문서에 적지 않습니다.

### 10-2. 값 암호화하기

빌드를 한 번 하면 로컬 Maven 저장소에 `jasypt-1.9.3.jar`가 받아져 있습니다. 이 jar로 암호화합니다.

```bat
java -cp "%USERPROFILE%\.m2\repository\org\jasypt\jasypt\1.9.3\jasypt-1.9.3.jar" ^
  org.jasypt.intf.cli.JasyptPBEStringEncryptionCLI ^
  input="암호화할값" ^
  password="<암호화키>" ^
  algorithm=PBEWITHHMACSHA512ANDAES_256 ^
  ivGeneratorClassName=org.jasypt.iv.RandomIvGenerator
```

출력의 `----OUTPUT----` 아래 문자열을 `ENC(...)` 안에 넣습니다.

> ⚠️ 위 명령은 cmd 히스토리에 키가 남을 수 있습니다. 실행 후 창을 닫고, 공용 PC에서는 실행하지 마세요.
> 운영 암호화 키는 **PL/운영 담당자만** 관리합니다.

---

## 11. 폐쇄망(사내 Nexus) 환경 설정

인터넷이 차단된 환경에서는 외부 저장소(Maven Central)에 접근할 수 없으므로 **사내 Nexus만** 사용하도록 설정합니다.

### 11-1. Maven Wrapper 다운로드 경로 변경

`.mvn/wrapper/maven-wrapper.properties`

```properties
distributionUrl=https://<사내Nexus주소>/repository/maven-public/org/apache/maven/apache-maven/3.9.12/apache-maven-3.9.12-bin.zip
```

### 11-2. Maven mirror 설정

`%USERPROFILE%\.m2\settings.xml` (없으면 새로 생성)

```xml
<settings>
  <mirrors>
    <mirror>
      <id>company-nexus</id>
      <name>Company Nexus</name>
      <url>https://<사내Nexus주소>/repository/maven-public/</url>
      <!-- 모든 저장소 요청을 Nexus로 보냄 (일부 라이브러리 pom에 선언된 repo.spring.io 차단 포함) -->
      <mirrorOf>*</mirrorOf>
    </mirror>
  </mirrors>
</settings>
```

> ❗ `pom.xml`에 `<repositories>`로 외부 저장소를 추가하지 마세요.

---

## 12. 프로젝트 구조와 코딩 규칙

### 12-1. 폴더 구조

```text
wcps-api
├─ .mvn/wrapper/                      Maven Wrapper 설정
├─ mvnw, mvnw.cmd                     Maven Wrapper 실행 스크립트
├─ pom.xml                            의존성/빌드 설정 (각 의존성 용도 주석 참고)
└─ src
   ├─ main
   │  ├─ java/com/ruda/wcp
   │  │  ├─ WcpApplication.java       애플리케이션 시작점
   │  │  ├─ global/                   유일한 공통 패키지 (module 을 import 하지 않는다)
   │  │  │  ├─ api/                   CommonResponse<T>, PageResponse<T>, PageCondition(page, size → LIMIT/OFFSET)
   │  │  │  ├─ exception/             ErrorCode, CommonErrorCode, BusinessException, GlobalExceptionHandler
   │  │  │  ├─ security/              SecurityConfig, JWT, 로그인 사용자·관리자·소속 권한 확인
   │  │  │  ├─ audit/                 BaseAuditModel, 변경 이력, 시스템·개인정보 접근 로그
   │  │  │  ├─ code/                  공통코드 조회·검증
   │  │  │  ├─ config/                DB 설정·스키마 점검, OpenApiConfig(Swagger 그룹)
   │  │  │  ├─ logging/               TraceIdFilter(로그·응답헤더 X-Trace-Id), SQL 로그
   │  │  │  ├─ excel/                 엑셀 생성
   │  │  │  ├─ util/                  MaskingUtils(이름·전화번호·이메일 마스킹) 등 범용 유틸
   │  │  │  └─ validation/            @YesNo 등 공통 검증 어노테이션
   │  │  └─ module/                   메뉴별 REST API (/api/<그룹>/<기능>)
   │  │     ├─ auth/                  로그인·내 정보·내 메뉴
   │  │     ├─ system/                user, organization, application, configuration, securitypolicy
   │  │     ├─ access/                role, userrole, menu, programapi
   │  │     ├─ master/                commoncode(★기준 예제), message, filepolicy
   │  │     ├─ platform/              file, notification, approval
   │  │     ├─ operation/             batch, errorlog, accesslog, datachangelog, personaldatalog
   │  │     └─ support/               datadictionary
   │  └─ resources
   │     ├─ application.yml           공통 설정 (profile 기본값, MyBatis, 로그 형식 등)
   │     ├─ application-local.yml     local: H2 인메모리 (팀 공용)
   │     ├─ application-dev.yml       dev  : MariaDB (환경변수 주입)
   │     ├─ application-prod.yml      prod : MariaDB (Swagger/SQL로그 강제 비활성)
   │     ├─ db/local/                 local H2 보정 스키마와 샘플 데이터 (DDL 은 빌드 시 database/migration 에서 복사, 배포 jar 제외)
   │     └─ mapper/                   MyBatis XML (Java 패키지와 1:1: 공통 global/<하위>, 업무 <그룹>/<기능>)
   └─ test/java/com/ruda/wcp          테스트 (main 과 같은 패키지 구조)
```

업무 기능 1개의 구성 (기준 예제 `module/master/commoncode`를 복사해 시작):

```text
module/master/commoncode/
├─ CommonCodeErrorCode.java     업무 오류 코드 (CMC_xxx) - ErrorCode 구현
├─ controller/                  CommonCodeController   /api/master/code-groups (GET 목록·상세, POST, PUT, DELETE)
├─ service/                     CommonCodeService      @Transactional(readOnly = true) + 변경 메서드만 @Transactional
├─ mapper/                      CommonCodeMapper       @Mapper 인터페이스
├─ dto/request/                 SearchRequest(PageCondition 상속), CreateRequest, UpdateRequest, SortType(정렬 화이트리스트)
├─ dto/response/                Response, DetailResponse (record)
└─ model/                       CodeGroup, Code (DB 매핑 전용, BaseAuditModel 상속 - 응답에 직접 노출 금지)
```

API 응답 형식 (`CommonResponse`):

```json
{ "success": true,  "code": "OK", "data": { "content": [], "totalCount": 0, "page": 1, "size": 20, "totalPages": 0 }, "traceId": "3e5a..." }
{ "success": false, "code": "COM_400", "message": "입력값을 확인해 주세요.", "fieldErrors": [{ "field": "codeGrpId", "message": "..." }], "traceId": "3e5a..." }
```

> 오류 문의를 받으면 응답의 `traceId`(또는 응답 헤더 `X-Trace-Id`)로 서버 로그를 검색합니다. 로그 형식: `2026-11-11 14:49:20.704  WARN [3e5add7b...] 11732 --- ...`

### 12-2. 꼭 지켜야 할 규칙 (KISA 시큐어코딩 · SonarQube CB · OWASP Dependency-Check · OWASP ZAP)

| 구분 | 규칙 |
|---|---|
| 계층 | Controller → Service → Mapper. Controller에는 비즈니스 로직·try-catch 금지 |
| 트랜잭션 | `@Transactional`은 Service에만. 조회는 `readOnly = true` |
| 주입 | 생성자 주입 (`@RequiredArgsConstructor`) |
| API 입출력 | Request/Response DTO 사용. Entity/VO/Map 직접 노출 금지 |
| 입력 검증 | Request DTO에 `@NotBlank`, `@Size` 등 + Controller에서 `@Valid` |
| SQL | MyBatis는 **`#{}`만 사용**. `${}` 금지. 동적 정렬은 Enum 화이트리스트 |
| 파일 | 업로드 확장자 화이트리스트, 경로 조작(`../`) 차단 (`commons-io` 사용) |
| 출력 | 사용자 입력을 HTML로 출력할 때 OWASP Encoder로 이스케이프 |
| 로그 | 개인정보·비밀번호·토큰을 로그에 남기지 않기 |
| 비밀정보 | 비밀번호/키/토큰 하드코딩 금지 → 환경변수 또는 `ENC(...)` |
| 예외 | 클라이언트에 stacktrace 노출 금지 (`server.error.include-stacktrace: never` 적용됨) |

### 12-3. MyBatis 작성 예시

```java
// src/main/java/com/ruda/wcp/module/master/commoncode/mapper/CommonCodeMapper.java
@Mapper
public interface CommonCodeMapper {
    Optional<CodeGroup> selectCodeGroup(@Param("codeGrpId") Long codeGrpId);
}
```

```xml
<!-- src/main/resources/mapper/master/commoncode/CommonCodeMapper.xml -->
<mapper namespace="com.ruda.wcp.module.master.commoncode.mapper.CommonCodeMapper">
    <select id="selectCodeGroup" resultType="com.ruda.wcp.module.master.commoncode.model.CodeGroup">
        SELECT code_grp_id, code_grp_nm      <!-- code_grp_nm → codeGrpNm 자동 변환 -->
          FROM tb_cmmn_code_grp
         WHERE code_grp_id = #{codeGrpId}    <!-- 반드시 #{} 사용 -->
    </select>
</mapper>
```

> `map-underscore-to-camel-case: true` 설정으로 `code_grp_nm` 컬럼이 `codeGrpNm` 필드에 자동 매핑됩니다.
> 동적 정렬은 `${}` 대신 enum 이름으로 분기한 고정 SQL을 씁니다 (`CommonCodeMapper.xml`의 `<choose>` 참고).
> 페이징은 `LIMIT #{size} OFFSET #{offset}` (`PageCondition`), SQL은 MariaDB·H2 공통 문법으로 작성합니다.

---

## 13. 자주 발생하는 문제 (Troubleshooting)

### 업무 대시보드의 결재 대기·진행 중인 결재 조회 실패

`/wcps/user/myw/dash-main`에서 결재 조회 실패가 표시되면
`/wcps/api/platform/approvals/waiting`, `/wcps/api/platform/approvals/mine?status=PROGRESS`의
응답 상태와 `traceId`에 해당하는 서버 로그를 확인합니다.

- 로그에 `Table '...tb_aprv_doc' doesn't exist` 또는 `tb_aprv_line` 누락이 있으면
  기존 DB에 전자결재 스키마가 반영되지 않은 상태입니다. dev/prod는 기동 시 자동 초기화하지 않습니다.
- DB 담당자가 접속 대상과 백업을 확인한 뒤 기존 증분 패치
  [CHANGEDDL_2026-11.sql](../database/seed/CHANGEDDL_2026-11.sql)의 전자결재 섹션(`P20261116_add_approval.sql`)을 적용합니다.
  기존 데이터가 있는 DB에는 테이블을 삭제하는 전체 생성 스크립트를 실행하지 않습니다.
- 로그인한 상태에서 두 API가 `success: true`와 배열 `data`를 반환하는지 확인하고
  화면의 **결재 다시 조회** 또는 **새로고침**을 실행합니다. 문서가 없을 때는 건수 `0`이 정상입니다.
- 알림·일정·공지의 **준비 중인 정보입니다**는 아직 운영 API가 연결되지 않은 별도 안내입니다.
  결재 오류를 숨기기 위해 빈 목록이나 미리보기 데이터로 대체하지 않습니다.

### 결재 대기함 구분 칩(긴급·결재·합의·대결·지연) 건수가 모두 0으로 표시됨

`/wcps/pages/apr/box-wait.html`에서 서버는 정상 응답하는데 칩 건수만 `0`으로 보이는 증상입니다.

- **원인**: 칩 건수 계산(`renderFilterChips()`)이 화면을 처음 그릴 때 한 번만 실행되어, 목록이 비어 있던
  시점의 `0`이 조회 완료 후에도 갱신되지 않았습니다. API·DB 문제가 아닙니다.
- **확인**: `logs/wcps-api.log`에서 `ApprovalMapper.selectWaitingDocuments`·`selectWaitingLineMeta`가
  `조회 N건`으로 기록되는지 봅니다. N이 0보다 크면 서버는 정상이므로 화면 갱신 문제입니다.
- **조치**: `box-wait-screen.js`의 `renderList()`가 호출될 때마다 칩도 다시 그리도록 수정했습니다
  (조회·필터 변경·결재 처리 후 갱신 시 건수 재계산). 프런트만 바뀌었으므로 서버 재시작은 필요 없고
  브라우저 강제 새로고침(Ctrl+F5)으로 반영합니다.
- **참고**: 합의·대결·지연 구분은 `GET /api/platform/approvals/waiting` 응답의 `lineRole`(APPROVAL/AGREE),
  `proxy`, `delayed`(기안 후 4일 경과) 값으로 판정합니다. 이 값이 없으면 해당 칩은 계속 `0`입니다.
- **미확인**: 칩을 누르면 버튼이 다시 그려져 키보드 포커스가 사라질 수 있습니다(개선 후보).

| 증상 | 원인 | 해결 |
|---|---|---|
| `DB 접속 정보가 설정되지 않았습니다: [...]` | dev/prod 에서 DB 환경변수 누락 | [5-1](#5-1-사용하는-환경변수)의 `WCP_DB_*` 3개 설정. 로컬 개발이면 `SPRING_PROFILES_ACTIVE`를 지우고 local 로 실행 |
| `Cannot load driver class: org.h2.Driver` | 실행 jar 를 local profile 로 실행 | jar 는 dev/prod 로만 실행. local 은 `mvnw.cmd spring-boot:run` 또는 IDE |
| local 에서 만든 데이터가 사라짐 | H2 인메모리 DB (정상) | 유지할 데이터는 `database/seed/h2_base_data.sql` 또는 CHANGESQL 에 작성한 뒤 `python database/tools/build_db_scripts.py` 로 `h2_crt_data.sql` 재생성 |
| `'java'은(는) 내부 또는 외부 명령...` | `JAVA_HOME`/`Path` 미설정 | [2-1](#2-1-jdk-21) 다시 확인 후 **새 cmd** 열기 |
| `JAVA_HOME environment variable is not defined correctly` (`mvnw.cmd` 실행 시) | `JAVA_HOME`이 `bin`까지 포함하거나 잘못됨 | `JAVA_HOME`은 `...\jdk21` (bin 제외) |
| (dev) health가 `DOWN` / `Access denied for user 'wcp_app'` | DB 비밀번호 오타 | `echo %WCP_DB_PASSWORD%`로 확인, [5장](#5-환경변수-설정) |
| (dev) `Connection refused` / `Could not connect to address=(host=localhost)(port=3306)` | MariaDB 미실행 | 서비스(`services.msc`)에서 MariaDB 시작 |
| (dev) `Unknown database 'wcp'` | DB 미생성 | [4-2](#4-2-db와-계정-생성) 실행 |
| `Port 8282 was already in use` | 다른 프로그램이 8282 사용 | `netstat -ano \| findstr :8282`로 PID 확인 후 종료, 또는 `set SERVER_PORT=8283` |
| `class path resource [...] cannot be opened because it does not exist` | 라이브러리 jar 다운로드 누락 | `mvnw.cmd -U clean verify` (강제 재다운로드) |
| Lombok 메서드(`getXxx`)를 IDE가 못 찾음 | Annotation Processing 꺼짐 | [8-4](#8-4-lombok) 확인 |
| 한글 깨짐 | 파일/콘솔 인코딩 | IDE 인코딩 UTF-8 ([8-3](#8-3-인코딩-한글-깨짐-방지)), cmd는 `chcp 65001` |
| `/actuator/health`, `/api/...` 가 404 | context-path `/wcps` 누락 | URL 앞에 `/wcps` 추가 (예: `/wcps/actuator/health`) |
| `/wcps/api/...` 호출 시 401 | 정상 동작 (인증 미구현) | [7-3](#7-3-보안-정책-현재-기본값) 참고 |
| POST 호출 시 403 | CSRF 토큰 누락 | `X-XSRF-TOKEN` 헤더 전송 |
| `No MyBatis mapper was found` 경고 | 아직 매퍼가 없음 | 정상. 매퍼 추가 시 사라짐 |

해결되지 않으면 **실행 로그의 첫 번째 `ERROR`와 `Caused by:` 줄**을 복사해 PL에게 공유하세요. (비밀번호 등 민감정보는 지우고 공유)

## 역할별 실시간 대시보드 API

두 API는 입력 파라미터가 없는 읽기 전용 GET이며 실제 URL에는 context-path `/wcps`를 붙입니다.
성공 응답은 공통 `CommonResponse`의 `success: true`, `code: "OK"`, `data`와 `traceId`입니다.

| API | 허용 역할 (WCP) | `data` 필드 (모두 정수 건수) |
|---|---|---|
| `GET /api/dashboard/admin` | `SYS_ADMIN` | `totalUsers`, `activeUsers`, `lockedUsers`, `todayUniqueUsers` |
| `GET /api/dashboard/developer` | `DEVELOPER` 또는 `SYS_ADMIN` | `todayErrors`, `openErrors`, `failedBatches` |

- 인증은 기존 Security 필터와 `CurrentUserProvider`, 역할은 매 요청 `AuthMapper.selectActiveRoleCodes`로 재확인합니다.
  미인증은 401, 유효 역할이 없으면 `COM_403`/403입니다. 메뉴 UI 권한이나 세션 authority만으로 허용하지 않습니다.
  기존 조회와 동일하게 사용 중인 계정·권한그룹, WCP 시스템 일치, 할당 시작일/종료일(양끝 포함)을 적용합니다.
  역할 유효일 판단은 기존 AuthMapper의 DB `CURRENT_DATE` 정책이며 공통 인증·인가 정책은 변경하지 않습니다.
- 오늘 집계 범위는 `DateTimeUtils`의 **Asia/Seoul 오늘 00:00 이상, 다음 날 00:00 미만**입니다.
  DB `DATETIME(3)` 기록도 기존 한국 현지 시각 저장 기준을 따릅니다.
- `totalUsers`: `tb_user` 전체 계정(미사용 포함).
  `activeUsers`: `use_yn='Y' AND status_code='ACTIVE' AND lock_yn='N'`.
  `lockedUsers`: `use_yn='Y' AND lock_yn='Y'` (상태 코드만 LOCKED인 계정은 포함하지 않음).
- `todayUniqueUsers`: 오늘 `tb_user_lgn_his`의 `LOGIN`·`SUCCESS`에 대해 `COUNT(DISTINCT user_id)`.
  반복 접속은 1명, NULL ID·실패·로그아웃은 제외하며 현재 계정 사용/잠금 상태로 과거 성공 이력을 제외하지 않습니다.
- `todayErrors`: 오늘 `tb_sys_log.log_type_code='ERROR'` 건수.
  `openErrors`: 날짜 제한 없이 ERROR 중 `OPEN`/`IN_PROGRESS` 건수(조치 상태 NULL 제외).
  기존 운영 오류 목록과 동일하게 **모든 시스템 및 sys_id 미지정 로그**를 포함합니다.
- `failedBatches`: **WCP 소속** `tb_batch_job.last_result_code='FAIL'`인 작업 수.
  마지막 결과 기준이므로 실행일 제한 및 사용 여부 필터는 없습니다. 실패 실행 이력 횟수가 아닙니다.
- 데이터가 없으면 집계는 0이며 연계 이력 미구현 항목은 응답 필드·샘플 데이터로 만들지 않습니다.
  서비스는 저장·변경을 수행하지 않으며 기존 공통 요청 로깅은 유지합니다.

재사용 자산: `CommonResponse`, `CamelHashMap`, `DateTimeUtils`, `CurrentUserProvider`,
`AuthMapper.selectActiveRoleCodes`, `PlatformCodes`, `PlatformSql.wcpSysId`, 공통 예외 처리.
보안 검토 대상은 신규 대시보드 Service의 역할별 서버 인가 및 집계 데이터 범위입니다.
스키마·시드·SecurityConfig·공통 인가 로직은 변경하지 않습니다.

검증: `mvnw.cmd "-Dtest=DashboardIntegrationTest,DashboardMapperTest,DashboardServiceTest" test`.
H2에서 401/403·역할 유효기간·시스템 범위·계정 상태·중복 접속·밀리초 경계를 검증합니다.
별도 입력이 없어 400 입력 검증 대상은 없으며 MariaDB 실환경 성능·시각 설정·Sparrow 검사는 별도 확인 대상입니다.

## CMN_HELP 본인 문의 API

실제 URL에는 `/wcps`를 붙입니다. **SYS_ADMIN도 본인 문의만** 조회·수정·취소합니다.
관리자 전체 조회·답변 등록, 삭제·첨부파일·알림·서버 멱등성은 제공하지 않습니다.
성공·오류 응답은 `CommonResponse`, 페이지는 `PageResponse`, 저장 결과는 `SaveResponse`를 재사용합니다.

| 메서드·경로 | HTTP | `data` / 조건 |
|---|---|---|
| `GET /api/support/inquiries` | 200 | `content,totalCount,totalPages,page,size` |
| `GET /api/support/inquiries/{inquiryId}` | 200 | 본인 상세·공개 답변 |
| `POST /api/support/inquiries` | 201 | `{id,version}`. 초기 상태 `RECEIVED` |
| `PUT /api/support/inquiries/{inquiryId}` | 200 | `{id,version}`. 본인·`RECEIVED`·version 일치 |
| `PATCH /api/support/inquiries/{inquiryId}/cancel` | 200 | `{id,version}`. 같은 조건으로 `CANCELED` 전환, 행 보존 |

- 목록 입력: `keyword`(trim·최대 100자·제목 부분 검색),
  `typeCode`(빈 값 또는 `QUESTION/ERROR/IMPROVEMENT`),
  `statusCode`(빈 값 또는 `RECEIVED/IN_PROGRESS/ANSWERED/CANCELED`),
  `page`(기본 1, 최대 100000), `size`(기본 20, 최대 100).
  정렬은 `created_at DESC, inquiry_id DESC`이며 COUNT·목록에 동일한 소유자 조건을 적용합니다.
- 등록 입력: `{typeCode,title,body,relatedScreenCode?}`.
  제목·본문은 trim 후 필수이며 각각 최대 100/2000자입니다. 유형에 `OTHER`는 없습니다.
  `relatedScreenCode`는 실제 `tb_menu.menu_code VARCHAR(20)`에 맞춰 **최대 20자**,
  영문 대문자로 시작하는 대문자·숫자·밑줄 형식이며 사용 중인 WCP 메뉴 존재를 확인합니다.
  생략·빈 문자열은 NULL, 임의 URL은 허용하지 않습니다.
- 수정은 등록 필드에 필수 `version`(ISO LocalDateTime)을 추가합니다.
  취소 입력은 `{version}`뿐입니다. 상세·저장 응답에서 받은 version을 그대로 보냅니다.
  `updated_at DATETIME(3)`이 version이며 같은 밀리초에도 갱신 SQL이 최소 1ms 증가시킵니다.
  PK·소유자·`RECEIVED`·기존 version을 한 SQL에서 비교해 처리 시작·답변과의 경합도 덮어쓰지 않습니다.
- 목록 필드: `inquiryId,typeCode,title,statusCode,createdAt,updatedAt`.
  상세는 여기에 `body,relatedScreenCode,version,answer`를 추가합니다.
  미답변 `answer`는 null, 답변은 `{body,answeredAt}`입니다. 소유자·내부 답변자·감사 수행자는 노출하지 않습니다.
- 로그인과 기존 CSRF 정책을 유지합니다. 모든 저장 요청에 기존 `X-XSRF-TOKEN` 헤더가 필요합니다.
  매 동작마다 유효한 WCP `CMN_HELP` 메뉴의 `inquire_yn`(GET), `create_yn`(POST),
  `update_yn`(PUT·취소)을 서버에서 확인합니다. 활성·비잠금 사용자, 사용 중인 메뉴·권한그룹,
  같은 시스템과 할당 유효기간이 필요하며 SYS_ADMIN 우회는 없습니다.
  **패치는 기존 메뉴 권한을 자동 부여하지 않습니다.** 미부여 환경은 기존 권한관리로 필요한 권한만 부여해야 합니다.
- 오류: 입력·version 형식 400(`COM_400`), 미인증 401, 기능 권한 없음 403,
  권한이 있으나 타인·없는 ID 404(`COM_404`), 처리 시작·답변·취소 상태 409(`INQ_001`),
  version 불일치 또는 사전 확인 이후 경쟁 갱신 409(`INQ_002`). CSRF 오류는 기존 보안 응답을 유지합니다.
- 본문은 일반 텍스트 그대로 보관·JSON 반환합니다. 클라이언트는 `textContent`로 출력해야 합니다.
  문의 제목·본문·검색어가 바인딩된 SQL은 local/dev DEBUG에서도 기존 SQL 로거의 제외 목록으로 보호합니다.
  인증·CSRF·헤더·의존성과 공통 호출 인터페이스는 변경하지 않습니다.

### DB 반영과 검증

- 단일 원본: `database\migration\V001__create_tables.sql`의 `tb_inquiry`.
  FK는 `tb_user.user_id`, 인덱스는 소유자·생성시각·ID 및 소유자·상태·생성시각·ID입니다.
  상태·유형·답변 필드의 일관성을 CHECK로 제한하고 감사 컬럼 4종을 기록합니다.
- local 신규 기동본: 원본을 기존 `database\tools\generate_h2_schema.py`로 변환한
  `src\main\resources\db\local\h2_crt_schema.sql`. 이번 변경은 문의 테이블 추가뿐이며 데이터 생성본은 변경하지 않았습니다.
- **기존 DB는 전체 초기화 스크립트를 실행하지 않습니다.** 백업·검증 후 대상 schema를 선택하고
  MariaDB는 `database\seed\P20261119_create_inquiry_mariadb.sql`,
  H2(MODE=MariaDB)는 `src\main\resources\db\local\h2\h2_change_schema.sql`의 `tb_inquiry` 구간(재실행 가능)을 적용합니다.
  테이블이 이미 있으면 중단하도록 작성했으며 기존 데이터·메뉴·권한을 삭제·수정하지 않습니다.
  MariaDB DDL은 자동 커밋되므로 운영 DB에는 별도 변경 절차로 적용합니다.
- 문의 회귀 테스트(`wcps-api` 디렉터리):
  `mvnw.cmd "-Dtest=InquiryIntegrationTest,InquiryServiceTest,InquiryMapperTest" test`.
  인증·CSRF·검증·메뉴 동작별 권한·관리자 포함 소유권·검색·페이징·감사·답변 조회·409,
  동일 버전 동시 갱신, H2 단독 패치의 데이터 보존을 검증합니다.
- MariaDB 실환경 적용·실행과 SonarQube Community Build·OWASP Dependency-Check·OWASP ZAP는 별도 실행 대상입니다.
  검토 초점은 입력 상한·상태와 version 경합, SQL 바인딩·소유권·기능 권한 및 본문 로그 비노출입니다.
  의존성·인증 설정·파일 업로드·헤더 변경은 없습니다.

---

## 14. global 패키지 점검 결과 (2026-12-29)

`com.ruda.wcp.global` 의 코드 본문과 관련 설정을 읽고, 의심 지점은 임시 테스트(확인 후 삭제)로 재현했습니다.
`global` → `module` import 는 0건이며 관리자 확인·JWT·암호화·파일 경로 처리에서 큰 결함은 찾지 못했습니다.
아래 항목은 **아직 수정하지 않았습니다.** 고치면 이 표에서 지웁니다.

### 14-1. 먼저 고칠 것

| 순위 | 문제 | 영향·조치 | 확인 |
|---|---|---|---|
| 1 | `application-dev.yml` 에 DB 비밀번호 기본값이 있고 파일이 Git 에 올라가 있음 | DB 비밀번호 변경 후 기본값 삭제(파일에서 지워도 Git 기록에는 남음) | 확인됨 |
| 2 | `SchemaConsistencyChecker` 점검 목록에 게시판 새 컬럼·테이블이 없음 | SQL 미적용 DB 도 기동 때 경고가 없고 게시판에서 오류 | 확인됨 |
| 3 | `GlobalExceptionHandler` 가 업로드 요청 오류를 처리하지 않음 | 파일 없는 `POST /api/com/files` 가 400 이 아니라 500. 10MB 초과도 같을 수 있음 | 파일 누락은 재현, 용량 초과는 추정 |
| 4 | SQL 로그의 개인정보 제외가 "빼는 목록" 방식 | `EmployeeMapper`·`PartnerMapper` 등 local·dev 로그에 개인정보 가능, 새 Mapper 도 기본 기록 | 목록 누락 확인됨 |

### 14-2. 보안 보완

- CSP 에 `base-uri`·`form-action`·`object-src` 가 없고 `Permissions-Policy` 헤더가 없습니다(ZAP 점검 기준 미달).
- `SysLogInterceptor` 가 오류 스택 전체를 DB 에 저장합니다. 예외 메시지에 개인정보가 섞이면 그대로 남습니다.

### 14-3. 정리 대상

- `application-prod.yml` 의 `swagger-ui` 설정이 `decorator` 아래로 잘못 들여쓰기됨(공통 설정이 꺼 두어 현재 영향 없음)
- `AmountUtils`·`FormatUtils`·`UploadPathUtils` 는 사용처와 테스트가 없음
- `global.api` 와 `global.exception` 이 서로 참조
- `SqlLoggingInterceptor`·`HistoryRecorder` 에 업무 Mapper 이름·대상 코드가 있음(`global` 이 업무를 알고 있음)
- `MaskingUtils.maskEmail` 은 `@` 앞이 2글자 이하면 가려지지 않음
- `OpenApiConfig` 문서 그룹에 `portal`·`content`·`admin`·`dev`·`com` 경로 누락
- 이 README 의 [7-3 보안 정책](#7-3-보안-정책-현재-기본값)이 현재 JWT 인증 구성과 맞지 않음

### 14-4. 확인하지 않은 것

`CodeKeys` 상수 목록과 주석 내용은 검토하지 않았습니다. SonarQube Community Build·OWASP Dependency-Check·OWASP ZAP 는 **미실행**입니다.
