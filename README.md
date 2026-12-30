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
15. [공공데이터·Open API 사용 방법](#15-공공데이터open-api-사용-방법)

---

## 1. 프로젝트 개요

| 항목 | 값 |
|---|---|
| Java | 컴파일 대상 17 (`pom.xml` `java.version`), 개발 PC 는 JDK 21 사용 |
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
| `local` (기본값) | H2 인메모리 (MariaDB 호환 모드) | `application-local.yml` | 기동 시 `db/local/h2_crt_schema.sql`(최종 스키마 생성본), `db/local/h2_crt_data.sql`(최종 데이터), 자동 실행(생성 도구: `database/tools/build_db_scripts.py`). 서버 종료 시 초기화 |
| `dev` | MariaDB | `application-dev.yml` | `../database/migration/`, `../database/seed/` 스크립트로 수동 반영 |
| `prod` | MariaDB | `application-prod.yml` | `../database/migration/`, `../database/seed/` 스크립트로 수동 반영 |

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

> 📌 테이블 생성 스크립트(DDL)는 상위 폴더의 `..\database\migration\`(`V001__create_tables.sql` 이 기준), 데이터·월별 변경은 `..\database\seed\` 에서 관리합니다.
> DDL은 `wcp_app`이 아닌 **관리자 계정으로** 실행합니다.

### 4-4. 데이터 패치 실행

이 스크립트는 `dev` MariaDB 전용입니다. `local`은 기존 H2 자동 초기화를 사용하므로 실행하지 않습니다.
`SPRING_PROFILES_ACTIVE=dev`와 `WCP_DB_URL`, `WCP_DB_USERNAME`, `WCP_DB_PASSWORD`를 현재 PowerShell 프로세스에 설정한 뒤 실행합니다.
로컬 `mariadb` 또는 `mysql` 클라이언트가 없으면 Docker의 `mariadb:10.11` 클라이언트를 자동으로 사용합니다.

```powershell
# 접속 대상과 실행 방식만 확인
..\database\apply-patch.ps1 -Patch CHANGESQL_2026-11.sql

# 실제 반영
..\database\apply-patch.ps1 -Patch CHANGESQL_2026-11.sql -Apply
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
| `WCP_*_SERVICE_KEY`, `WCP_NAVER_CLIENT_*` | 선택 | 선택 | 날씨·환율·사업자 확인 등 Open API 인증키 ([15장](#15-공공데이터open-api-사용-방법)) |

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
rem 저장소에 양식 파일이 없으므로 .env.dev 를 새로 만듭니다
type nul > .env.dev
run-dev.cmd
```

- `.env.dev`(git 제외)에 `SPRING_PROFILES_ACTIVE=dev` 와 `WCP_DB_URL`·`WCP_DB_USERNAME`·`WCP_DB_PASSWORD` 를 적습니다.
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

| 경로 (context-path `/wcps` 뒤) | 접근 |
|---|---|
| `/actuator/health`, `/actuator/info` | 누구나 |
| `GET /api/auth/csrf`, `POST /api/auth/login`·`account-requests`·`refresh`·`logout` | 로그인 없이 호출 (상태 변경은 CSRF 토큰 필요) |
| 그 외 `/api/**` | Access 쿠키의 JWT 인증 + 세션 버전 일치 → 미인증 **401**. 업무 권한은 각 Service 가 다시 확인 |
| 위에 없는 경로 | 모두 거부 |

- 서버 세션을 만들지 않습니다(STATELESS). 로그인 폼과 HTTP Basic 은 꺼져 있습니다.
- POST/PUT/PATCH/DELETE 는 **CSRF 토큰**이 필요합니다. 서버가 `XSRF-TOKEN` 쿠키를 내려주면 프런트는 같은 값을 `X-XSRF-TOKEN` 헤더에 담아 보냅니다.
- 로그인하지 않고 `/wcps/api/...` 를 호출하면 401 이 나는 것이 **정상**입니다. Nginx 경유 주소는 `http://localhost/wcps/api/...` 입니다.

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

아래 구조는 현재 작업 트리의 실제 디렉터리를 기준으로 정리했습니다.
1레벨은 빌드·실행·DB·문서·테스트의 기본 구조, 2레벨은 Java의 세 영역,
3레벨은 각 영역 및 리소스·테스트의 마지막 하위 디렉터리까지 설명합니다.
트리의 단위는 디렉터리며 개별 파일은 진입점과 역할을 설명하는 데 필요한 경우에 표시합니다.

#### 12-1-1. 1레벨 기본 구조

```text
wcps-api/
├─ .mvn/wrapper/maven-wrapper.properties  Maven Wrapper가 사용할 Maven 배포 설정
├─ mvnw, mvnw.cmd                        Unix 계열 및 Windows용 Maven Wrapper
├─ pom.xml                               의존성, 컴파일·테스트·패키징, 리소스 포함·제외 규칙
├─ run-dev.cmd                           Windows 개발 실행 스크립트
├─ README.md                             실행 방법, 프로필 및 개발 규칙 안내
├─ database/
│  └─ migration/                         DB 변경 SQL과 대응하는 롤백 SQL
├─ docs/
│  └─ position-api-contract.md           직위 화면 API 상세 계약
├─ src/
│  ├─ main/
│  │  ├─ java/com/ruda/wcp/              애플리케이션 진입점과 Java 소스
│  │  └─ resources/                      Spring 설정, MyBatis XML, 환경별 DB SQL
│  └─ test/
│     ├─ java/com/ruda/wcp/              단위·매퍼·컨트롤러 계약·통합 테스트
│     └─ resources/config/               테스트에서 사용하는 로컬 설정
├─ target/                               Maven 빌드 산출물과 테스트 결과
└─ logs/                                 로컬 실행 로그
```

- `database/migration/`의 `CHANGEDDL_20261228_aprv_line_proxy.sql`과
  `CHANGEDDL_20261228_aprv_line_proxy_rollback.sql`은 결재 대결 변경과 롤백의 한 쌍입니다.
- 환경 변수와 키는 환경 설정에서 주입합니다. 운영 배포본에 포함되는 SQL·리소스는 `pom.xml`의 빌드 규칙을 따릅니다.
- `.git/`, `.idea/`, `.claude/` 등 저장소·개발 도구 메타데이터는 업무 소스 구조에서 제외했습니다.

#### 12-1-2. 2레벨 Java 기본 영역

```text
src/main/java/com/ruda/wcp/
├─ WcpApplication.java    Spring Boot 시작점
├─ global/                전역 공통 처리와 횡단 관심사
├─ module/                업무 도메인별 REST API와 내부 로직
└─ integration/           외부 기관 데이터와 통신하는 연계 구현
```

| 위치 | 역할 | 파일을 찾는 기준 |
| --- | --- | --- |
| `global` | 공통 응답, 권한, 예외, 감사, 로깅, 검증 | 여러 업무가 같은 방식으로 사용하는 기능을 찾습니다. |
| `module` | 메뉴와 업무 규칙에 따른 조회·처리 | 홈, 결재, 조직, 근태, 공지처럼 화면이 속한 업무 영역을 찾습니다. |
| `integration` | 제공처별 외부 API 호출과 응답 해석 | 기상청·에어코리아·공공데이터 등 원천 제공처의 연계 구현을 찾습니다. |

`module/operation/integration/`은 인터페이스 운영 관리, `integration/publicdata/`는 외부 공공데이터 호출 구현입니다.
홈의 정보 카드 구성·수집 작업 위치는 `module/portal/info/`이며, 원천 수집과 호출은
`integration/publicdata/`에서 확인합니다.

#### 12-1-3. 3레벨 상세 구조

##### A. 전역 공통 `global`


```text
global/
├─ api/  공통 응답·페이지 조건·카드 조회 상태
├─ audit/  등록·수정 공통 필드, 이력 및 감사 로그 기록
├─ code/  공통코드 조회·유효성 검증과 업무 코드 상수
├─ config/  데이터소스·DB 연결·스키마 검사, Swagger 설정
├─ excel/  엑셀 생성 공통 유틸리티
├─ exception/  공통 오류 코드와 예외를 HTTP 응답으로 변환
├─ logging/  요청 추적 ID와 SQL 로깅
├─ security/  인증 필터·JWT 쿠키·현재 사용자 및 관리자 권한 확인
├─ openapi/  외부 Open API 호출기·설정·응답 해석
├─ util/  날짜·금액·JSON·마스킹 등 공통 처리
└─ validation/  공통 입력 형식과 검증 어노테이션
```

대표 파일은 `api/CommonResponse.java`, `api/PageResponse.java`, `api/PageCondition.java`,
`exception/GlobalExceptionHandler.java`, `logging/TraceIdFilter.java`, `config/OpenApiConfig.java`입니다.
요청 추적과 오류 응답을 확인할 때는 예외 처리와 로깅을 함께 봅니다.

##### B. 업무 모듈 `module`

```text
module/
├─ access/  접근 제어와 화면·API 권한
│  ├─ menu/  메뉴 트리와 메뉴 관리
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ admin/  관리 화면용 기능
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ menuauth/  메뉴 접근 권한
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ program/  프로그램·API 등록과 조회
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ role/  역할 관리
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ usergroup/  사용자 그룹
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ admin/  관리 화면용 기능
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  └─ userrole/  사용자와 역할의 매핑
│     ├─ controller/  요청 검증과 REST 진입점
│     ├─ dto/  요청과 응답의 데이터 계약
│     │  ├─ admin/  관리 화면용 기능
│     │  ├─ request/  요청 입력값과 검증 규칙
│     │  └─ response/  화면과 API에 반환하는 데이터
│     ├─ mapper/  MyBatis 매퍼 인터페이스
│     ├─ model/  DB 매핑·내부 처리 모델
│     └─ service/  업무 흐름·조회·상태 변경
├─ adminportal/  관리자 포털 전용 업무
│  ├─ contentadmin/  콘텐츠 운영
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ dashboard/  관리자 홈과 현황 집계
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  └─ ops/  운영 화면
│     ├─ controller/  요청 검증과 REST 진입점
│     ├─ dto/  요청과 응답의 데이터 계약
│     ├─ mapper/  MyBatis 매퍼 인터페이스
│     └─ service/  업무 흐름·조회·상태 변경
├─ auth/  로그인·세션·본인 정보 및 메뉴
│  ├─ controller/  요청 검증과 REST 진입점
│  ├─ dto/  요청과 응답의 데이터 계약
│  │  ├─ request/  요청 입력값과 검증 규칙
│  │  └─ response/  화면과 API에 반환하는 데이터
│  ├─ mapper/  MyBatis 매퍼 인터페이스
│  ├─ model/  DB 매핑·내부 처리 모델
│  └─ service/  업무 흐름·조회·상태 변경
├─ content/  공지·게시판·설문 등 소통 콘텐츠
│  ├─ attachment/  첨부파일
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ board/  게시판 게시물과 댓글
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ filepolicy/  파일 정책
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ library/  자료실
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ notice/  공지사항
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ notification/  알림 콘텐츠와 렌더링
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ participation/  행사 및 참여
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  └─ survey/  설문조사
│     ├─ controller/  요청 검증과 REST 진입점
│     ├─ dto/  요청과 응답의 데이터 계약
│     │  ├─ request/  요청 입력값과 검증 규칙
│     │  └─ response/  화면과 API에 반환하는 데이터
│     ├─ mapper/  MyBatis 매퍼 인터페이스
│     └─ service/  업무 흐름·조회·상태 변경
├─ devportal/  개발자 포털 전용 업무
│  ├─ catalog/  개발 자산 카탈로그
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ doc/  개발 문서
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ log/  개발 관련 로그
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ standard/  표준 및 검토
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ support/  개발 지원
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  └─ work/  개발 업무
│     ├─ controller/  요청 검증과 REST 진입점
│     ├─ dto/  요청과 응답의 데이터 계약
│     ├─ mapper/  MyBatis 매퍼 인터페이스
│     └─ service/  업무 흐름·조회·상태 변경
├─ document/  공유 문서
│  ├─ controller/  요청 검증과 REST 진입점
│  ├─ dto/  요청과 응답의 데이터 계약
│  ├─ mapper/  MyBatis 매퍼 인터페이스
│  ├─ model/  DB 매핑·내부 처리 모델
│  ├─ service/  업무 흐름·조회·상태 변경
│  └─ support/  기능 내부 보조 처리
├─ master/  업무 기준정보와 공통 설정
│  ├─ calendar/  영업일·휴일·마감일 기준
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ category/  분류 기준
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ commoncode/  공통코드 그룹과 코드 관리
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ message/  메시지 기준 관리
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ partner/  거래처 조회·관리와 사업자 확인
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ securitypolicy/  보안 정책 관리
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  └─ sysconfig/  시스템 설정 관리
│     ├─ controller/  요청 검증과 REST 진입점
│     ├─ dto/  요청과 응답의 데이터 계약
│     │  ├─ request/  요청 입력값과 검증 규칙
│     │  └─ response/  화면과 API에 반환하는 데이터
│     ├─ mapper/  MyBatis 매퍼 인터페이스
│     ├─ model/  DB 매핑·내부 처리 모델
│     └─ service/  업무 흐름·조회·상태 변경
├─ mywork/  개인 업무와 근태·휴가
│  ├─ attendance/  출퇴근 및 근태
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ dashboard/  개인 업무 대시보드 집계
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ leave/  휴가 신청과 연차
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ meeting/  회의실 예약
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ schedule/  개인 일정과 할 일
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  └─ workitem/  업무 항목
│     ├─ controller/  요청 검증과 REST 진입점
│     ├─ dto/  요청과 응답의 데이터 계약
│     │  ├─ request/  요청 입력값과 검증 규칙
│     │  └─ response/  화면과 API에 반환하는 데이터
│     ├─ mapper/  MyBatis 매퍼 인터페이스
│     └─ service/  업무 흐름·조회·상태 변경
├─ operation/  배치·운영 점검·로그·이력
│  ├─ batch/  배치 관리·실행
│  │  ├─ config/  기능 설정
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ executor/  배치 실행기
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  ├─ model/  DB 매핑·내부 처리 모델
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ check/  운영 점검
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ history/  변경·업무 이력 조회
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  │  ├─ request/  요청 입력값과 검증 규칙
│  │  │  └─ response/  화면과 API에 반환하는 데이터
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ integration/  업무 인터페이스 운영 관리
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  └─ log/  접속·오류 등 운영 로그와 상태
│     ├─ controller/  요청 검증과 REST 진입점
│     ├─ dto/  요청과 응답의 데이터 계약
│     │  ├─ request/  요청 입력값과 검증 규칙
│     │  └─ response/  화면과 API에 반환하는 데이터
│     ├─ mapper/  MyBatis 매퍼 인터페이스
│     └─ service/  업무 흐름·조회·상태 변경
├─ platform/  플랫폼 공통 업무 기능
│  └─ approval/  결재 문서·양식·결재선·대결·기안
│     ├─ controller/  요청 검증과 REST 진입점
│     ├─ dto/  요청과 응답의 데이터 계약
│     │  ├─ request/  요청 입력값과 검증 규칙
│     │  └─ response/  화면과 API에 반환하는 데이터
│     ├─ event/  업무 이벤트
│     ├─ mapper/  MyBatis 매퍼 인터페이스
│     ├─ model/  DB 매핑·내부 처리 모델
│     └─ service/  업무 흐름·조회·상태 변경
├─ portal/  일반사용자 홈과 포털 업무
│  ├─ dto/  2개 이상 포털 기능이 함께 쓰는 DTO
│  ├─ favorite/  즐겨찾기
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ home/  홈 집계·개인 설정·통합 검색
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  홈 전용 요청·응답
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ inbox/  공통 알림과 메시지함
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  ├─ info/  오늘의 정보 카드·날씨·환율 조회, 네이버 검색, 정시 수집 작업
│  │  ├─ controller/  요청 검증과 REST 진입점
│  │  ├─ dto/  요청과 응답의 데이터 계약
│  │  ├─ mapper/  MyBatis 매퍼 인터페이스
│  │  └─ service/  업무 흐름·조회·상태 변경
│  └─ servicerequest/  서비스 신청
│     ├─ controller/  요청 검증과 REST 진입점
│     ├─ mapper/  MyBatis 매퍼 인터페이스
│     └─ service/  업무 흐름·조회·상태 변경
├─ support/  사용자 지원 업무
│  └─ inquiry/  문의 접수와 답변
│     ├─ controller/  요청 검증과 REST 진입점
│     ├─ dto/  요청과 응답의 데이터 계약
│     │  ├─ request/  요청 입력값과 검증 규칙
│     │  └─ response/  화면과 API에 반환하는 데이터
│     ├─ mapper/  MyBatis 매퍼 인터페이스
│     ├─ model/  DB 매핑·내부 처리 모델
│     └─ service/  업무 흐름·조회·상태 변경
└─ system/  사용자·조직·인사 기준
   ├─ application/  신청 관리
   │  ├─ controller/  요청 검증과 REST 진입점
   │  ├─ dto/  요청과 응답의 데이터 계약
   │  │  ├─ request/  요청 입력값과 검증 규칙
   │  │  └─ response/  화면과 API에 반환하는 데이터
   │  ├─ mapper/  MyBatis 매퍼 인터페이스
   │  ├─ model/  DB 매핑·내부 처리 모델
   │  └─ service/  업무 흐름·조회·상태 변경
   ├─ appointment/  인사 발령
   │  ├─ controller/  요청 검증과 REST 진입점
   │  ├─ dto/  요청과 응답의 데이터 계약
   │  │  ├─ request/  요청 입력값과 검증 규칙
   │  │  └─ response/  화면과 API에 반환하는 데이터
   │  ├─ mapper/  MyBatis 매퍼 인터페이스
   │  ├─ model/  DB 매핑·내부 처리 모델
   │  └─ service/  업무 흐름·조회·상태 변경
   ├─ employee/  임직원 정보
   │  ├─ controller/  요청 검증과 REST 진입점
   │  ├─ dto/  요청과 응답의 데이터 계약
   │  │  ├─ request/  요청 입력값과 검증 규칙
   │  │  └─ response/  화면과 API에 반환하는 데이터
   │  ├─ mapper/  MyBatis 매퍼 인터페이스
   │  ├─ model/  DB 매핑·내부 처리 모델
   │  └─ service/  업무 흐름·조회·상태 변경
   ├─ organization/  조직 관리·운영 배정(겸직·부서 책임자)
   │  ├─ controller/  요청 검증과 REST 진입점
   │  ├─ dto/  요청과 응답의 데이터 계약
   │  │  ├─ admin/  조직 운영·배정 관리자용
   │  │  ├─ request/  요청 입력값과 검증 규칙
   │  │  └─ response/  화면과 API에 반환하는 데이터
   │  ├─ mapper/  MyBatis 매퍼 인터페이스
   │  ├─ model/  DB 매핑·내부 처리 모델
   │  └─ service/  업무 흐름·조회·상태 변경
   ├─ position/  직위 관리
   │  ├─ controller/  요청 검증과 REST 진입점
   │  ├─ dto/  요청과 응답의 데이터 계약
   │  │  ├─ request/  요청 입력값과 검증 규칙
   │  │  └─ response/  화면과 API에 반환하는 데이터
   │  ├─ mapper/  MyBatis 매퍼 인터페이스
   │  ├─ model/  DB 매핑·내부 처리 모델
   │  └─ service/  업무 흐름·조회·상태 변경
   ├─ user/  사용자 관리
   │  ├─ controller/  요청 검증과 REST 진입점
   │  ├─ dto/  요청과 응답의 데이터 계약
   │  │  ├─ request/  요청 입력값과 검증 규칙
   │  │  └─ response/  화면과 API에 반환하는 데이터
   │  ├─ mapper/  MyBatis 매퍼 인터페이스
   │  ├─ model/  DB 매핑·내부 처리 모델
   │  └─ service/  업무 흐름·조회·상태 변경
   └─ userleave/  사용자 연차 관리
      ├─ controller/  요청 검증과 REST 진입점
      ├─ dto/  요청과 응답의 데이터 계약
      │  ├─ request/  요청 입력값과 검증 규칙
      │  └─ response/  화면과 API에 반환하는 데이터
      ├─ mapper/  MyBatis 매퍼 인터페이스
      ├─ model/  DB 매핑·내부 처리 모델
      └─ service/  업무 흐름·조회·상태 변경
```

업무의 일반적인 흐름은 **Controller → Service → Mapper → MyBatis XML**입니다.
요청·응답 DTO는 `dto/` 또는 그 하위 `request/`, `response/`에 둡니다.
기능 폴더 바로 아래에는 오류 코드·상수처럼 여러 계층이 함께 쓰는 파일만 둡니다.
업무별 오류 코드는 해당 영역의 `*ErrorCode.java`에서 확인하고, DB 매핑용 모델은 응답 DTO로 변환합니다.

예를 들어 공통코드 관리에서는 `module/master/commoncode/controller/CommonCodeController.java`에서 요청을 받고,
`service/CommonCodeService.java`와 `mapper/CommonCodeMapper.java`를 거쳐
`src/main/resources/mapper/master/commoncode/`의 SQL을 실행합니다.
변경 트랜잭션과 정렬·페이징 규칙은 서비스 및 요청 타입에서 확인합니다.

##### C. 외부 연계 `integration`

```text
integration/
└─ publicdata/  외부 공공데이터 연계
   ├─ controller/  공공데이터 조회 API
   ├─ dto/  공공데이터·환율·경제통계·유가·지도검색·주소좌표 계약
   └─ service/  제공처별 호출과 응답 해석
```

`PublicDataService`(공공데이터포털), `ExchangeRateService`(수출입은행), `EconomicStatService`(한국은행),
`FuelPriceService`(오피넷), `MapSearchService`(브이월드), `AddressCoordService`(행안부)로 나뉩니다.
여러 업무가 함께 쓰는 호출기·설정·응답 해석·캐시는 `global/openapi/`, 좌표 변환은 `global/util/UtmkConverter.java`에 있습니다.

##### D. 애플리케이션 설정·SQL 리소스

| 파일 | 역할 |
| --- | --- |
| `src/main/resources/application.yml` | 공통 Spring 설정과 프로필 환경 설정 연결 |
| `src/main/resources/application-local.yml` | 로컬 H2 실행 설정 |
| `src/main/resources/application-dev.yml` | 개발 MariaDB 환경 설정 |
| `src/main/resources/application-prod.yml` | 운영 MariaDB 환경 설정 |
| `src/main/resources/application-openapi.yml` | 공공데이터 원천 주소와 환경 변수 기반 연계 설정 |
| `src/main/resources/logback-spring.xml` | 로그 출력과 파일 로깅 설정 |
| `src/test/resources/config/application-local.yml` | 테스트 클래스패스에서 사용하는 로컬 설정 |

`db/dev/`의 `create_schema.sql`, `create_data.sql`은 개발 초기 스키마·데이터입니다.
`db/local/`의 `h2_crt_*.sql`, `h2_change_*.sql`은 로컬 H2용 생성 및 보정 SQL입니다.
매퍼 XML은 `mapper/<업무 영역>/<기능>/` 또는 `mapper/global/<기능>/`에서 확인합니다.
SQL 수정 시 XML의 `namespace`와 statement ID를 Java 매퍼의 패키지·클래스·메서드와 함께 확인합니다.

```text
src/main/resources/
├─ db/
│  ├─ dev/
│  └─ local/
└─ mapper/
   ├─ access/
   │  ├─ menu/
   │  ├─ menuauth/
   │  ├─ program/
   │  ├─ role/
   │  ├─ usergroup/
   │  └─ userrole/
   ├─ adminportal/
   │  ├─ contentadmin/
   │  ├─ dashboard/
   │  └─ ops/
   ├─ auth/
   ├─ content/
   │  ├─ attachment/
   │  ├─ board/
   │  ├─ filepolicy/
   │  ├─ library/
   │  ├─ notice/
   │  ├─ notification/
   │  ├─ participation/
   │  └─ survey/
   ├─ devportal/
   │  ├─ catalog/
   │  ├─ doc/
   │  ├─ log/
   │  ├─ standard/
   │  ├─ support/
   │  └─ work/
   ├─ document/
   ├─ global/
   │  ├─ audit/
   │  ├─ code/
   │  └─ security/
   ├─ master/
   │  ├─ calendar/
   │  ├─ category/
   │  ├─ commoncode/
   │  ├─ message/
   │  ├─ partner/
   │  ├─ securitypolicy/
   │  └─ sysconfig/
   ├─ mywork/
   │  ├─ attendance/
   │  ├─ dashboard/
   │  ├─ leave/
   │  ├─ meeting/
   │  ├─ schedule/
   │  └─ workitem/
   ├─ operation/
   │  ├─ batch/
   │  ├─ check/
   │  ├─ history/
   │  ├─ integration/
   │  └─ log/
   ├─ platform/
   │  └─ approval/
   ├─ portal/
   │  ├─ favorite/
   │  ├─ home/
   │  ├─ inbox/
   │  ├─ info/
   │  └─ servicerequest/
   ├─ support/
   │  └─ inquiry/
   └─ system/
      ├─ application/
      ├─ appointment/
      ├─ employee/
      ├─ organization/
      ├─ position/
      ├─ user/
      └─ userleave/
```

##### E. 테스트 구조

테스트는 관련 운영 소스의 패키지 경로를 따라갑니다. 모든 운영 폴더에 테스트가 있는 형태는 아닙니다.
예를 들어 `global/security/`는 공통 보안 구성, `integration/publicdata/`는 원천 응답 해석·위치 조회,
`module/portal/home/controller/`는 홈 API 계약, `module/platform/approval/service/`는 결재 업무 흐름을 점검합니다.

```text
src/test/java/com/ruda/wcp/
├─ global/
│  ├─ config/
│  ├─ exception/
│  ├─ security/
│  └─ util/
├─ integration/
│  └─ publicdata/
└─ module/
   ├─ access/
   │  ├─ menu/
   │  │  └─ service/
   │  ├─ role/
   │  │  └─ service/
   │  └─ userrole/
   │     └─ service/
   ├─ adminportal/
   │  ├─ contentadmin/
   │  │  └─ mapper/
   │  └─ dashboard/
   │     └─ service/
   ├─ auth/
   │  └─ service/
   ├─ content/
   │  ├─ board/
   │  ├─ notice/
   │  │  └─ service/
   │  ├─ notification/
   │  │  └─ service/
   │  ├─ participation/
   │  │  ├─ mapper/
   │  │  └─ service/
   │  └─ survey/
   ├─ devportal/
   ├─ master/
   │  ├─ calendar/
   │  │  └─ service/
   │  ├─ message/
   │  │  └─ service/
   │  └─ partner/
   │     ├─ controller/
   │     └─ service/
   ├─ operation/
   │  └─ history/
   │     └─ mapper/
   ├─ platform/
   │  └─ approval/
   │     ├─ mapper/
   │     └─ service/
   ├─ portal/
   │  ├─ home/
   │  │  ├─ controller/
   │  │  └─ service/
   │  └─ info/
   └─ support/
      └─ inquiry/
         └─ mapper/
```

API 응답 형식 (`CommonResponse`):

```json
{ "success": true,  "code": "OK", "data": { "content": [], "totalCount": 0, "page": 1, "size": 20, "totalPages": 0 }, "traceId": "3e5a..." }
{ "success": false, "code": "COM_400", "message": "입력값을 확인해 주세요.", "fieldErrors": [{ "field": "codeGrpId", "message": "..." }], "traceId": "3e5a..." }
```

> 오류 문의를 받으면 응답의 `traceId`(또는 응답 헤더 `X-Trace-Id`)로 서버 로그를 검색합니다. 로그 형식: `2026-11-11 14:49:20.704  WARN [3e5add7b...] 11732 --- ...`

#### 12-1-4. 규모와 진입점 (2026-12-30 기준)

| 항목 | 수 |
|---|---|
| 운영 Java 파일 | 885 (`global` 87, `module` 783, `integration` 14) |
| Controller / Mapper 인터페이스 / Mapper XML | 108 / 86 / 87 |
| 테스트 Java 파일 | 45 |

| API 경로 | 사용 영역 |
|---|---|
| `/api/auth` | 로그인·재발급·계정 신청 |
| `/api/portal`, `/api/workflow`, `/api/dashboard` | 일반사용자 화면 |
| `/api/admin`, `/api/amm`, `/api/system`, `/api/access` | 관리자·권한·사용자 |
| `/api/master`, `/api/cim`, `/api/com` | 기준정보·공통 |
| `/api/content`, `/api/participate`, `/api/support` | 콘텐츠·참여·문의 |
| `/api/operation`, `/api/oam`, `/api/platform` | 운영·플랫폼 |
| `/api/dev` | 개발자 포털 |

| 정시 작업 (Asia/Seoul) | 시각 |
|---|---|
| 오늘의 정보 수집 `InfoCollectJob` | 기동 30초 뒤, 매시 10분 |
| 권한 만료 / 발령 적용 | 매일 00:10 |
| 사용자 그룹 동기화 | 매일 00:30 |
| 문의 자동 종료 | 매일 02:00 |
| 계정 신청 정리 | 매일 03:15 |
| 대결 시작 알림 | 매일 09:00 |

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
  [CHANGESQL_2026-11.sql](../database/seed/CHANGESQL_2026-11.sql)의 전자결재 섹션(`P20261116_add_approval.sql`)을 적용합니다.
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

> 2026-12-30 에 추가한 `global/openapi/` 와 `global/util/UtmkConverter` 는 이 점검 범위에 없었습니다.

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

### 14-4. 확인하지 않은 것

`CodeKeys` 상수 목록과 주석 내용은 검토하지 않았습니다. SonarQube Community Build·OWASP Dependency-Check·OWASP ZAP 는 **미실행**입니다.

---

## 15. 공공데이터·Open API 사용 방법

홈의 **오늘 날씨·환율·오늘의 정보**와 거래처의 **사업자 진위확인**을 켜는 방법입니다. STEP 1부터 차례로 따라 하세요.

```text
STEP 1 키 발급 → STEP 2 .env.dev 입력 → STEP 3 테이블 확인 → STEP 4 서버 실행 → STEP 5 확인
```

> 💡 화면은 외부 기관을 직접 부르지 않습니다. 서버가 인증키로 받아 DB에 저장하고, 화면은 저장한 값을 읽습니다.
> 사업자 진위확인과 네이버 검색만 버튼을 누를 때 서버가 바로 호출하며 결과를 저장하지 않습니다.

### 15-1. 화면별로 필요한 키

필요한 것만 발급받으면 됩니다. **키가 없는 항목은 호출하지 않고**, 나머지는 정상으로 동작합니다.

| 화면 | 정보 | 제공처 (신청할 데이터셋 번호) | `.env.dev` 변수 | 원천 코드 |
|---|---|---|---|---|
| 오늘 날씨 · 날씨/대기 | 기온·습도·바람 | 기상청 단기예보 조회서비스 (15084084) | `WCP_KMA_SERVICE_KEY` | `WX_NOW` |
| 오늘 날씨 · 날씨/대기 | 미세먼지·오존 | 에어코리아 대기오염정보 (15073861) | `WCP_AIR_SERVICE_KEY` | `AIR` |
| 오늘 환율(원) · 환율/증시/유가 | 매매기준율 (USD, JPY(100), EUR, CNH) | 한국수출입은행 환율 Open API | `WCP_EXIM_SERVICE_KEY` | `FX` |
| 환율/증시/유가 | KOSPI·KOSDAQ (전 영업일 종가) | 금융위원회 지수시세정보 (15094807) | `WCP_STOCK_SERVICE_KEY` | `STOCK` |
| 환율/증시/유가 | 경제통계 | 한국은행 ECOS | `WCP_ECOS_SERVICE_KEY` | `ECOS` |
| 환율/증시/유가 | 유가 | 한국석유공사 오피넷 | `WCP_OPINET_SERVICE_KEY` | `OIL` |
| 교통/생활 | 지하철·버스·약국 등 | **아직 구현하지 않았습니다** (화면에 '연동 준비 중') | - | - |
| 정책뉴스 | 정책 기사 제목·링크 | 문화체육관광부 정책브리핑 정책뉴스 (15095335) | `WCP_POLICY_SERVICE_KEY` | `NEWS` |
| 부동산/네이버 검색 | 아파트 매매 실거래가 | 국토교통부 실거래가 (15126469) | `WCP_MOLIT_SERVICE_KEY` | `APT_TRADE` |
| 부동산/네이버 검색 | 뉴스·블로그·웹 검색 | NAVER API HUB 검색 API | `WCP_NAVER_CLIENT_ID`, `WCP_NAVER_CLIENT_SECRET` | - |
| 거래처 정보 | 사업자 진위확인·상태조회 | 국세청 사업자등록정보 (15081808) | `WCP_NTS_SERVICE_KEY` | - |

> ⚠️ 지수시세(`STOCK`)는 이용 허락 조건(상업적 이용·변경 제한으로 읽힘)을 **먼저 확인**하세요. 확인 전에는 [15-7](#15-7-끄기와-다시-켜기)로 꺼 두는 것을 권합니다.
> 다른 원천도 신청 화면의 이용 조건과 하루 호출 한도를 확인하세요.

### 15-2. STEP 1. 인증키 발급

**① 공공데이터포털** (날씨, 대기, 증시, 정책뉴스, 실거래가, 사업자 확인)

1. `https://www.data.go.kr` 에 회원가입 후 로그인합니다.
2. 검색창에 위 표의 **데이터셋 번호**를 입력합니다.
3. **[활용신청]** 을 누릅니다. 서비스마다 따로 신청해야 합니다.
4. 마이페이지에서 **일반 인증키(Decoding)** 를 복사합니다.

> ⚠️ 반드시 **Decoding** 키를 복사하세요. Encoding 키를 넣으면 두 번 인코딩되어 실패합니다.
> 💡 키는 계정당 하나이므로 `WCP_DATA_SERVICE_KEY` 하나에만 넣어도 위 6개 서비스에 적용됩니다.

**② 그 밖의 기관** (각 사이트에서 Open API 인증키 신청)

| 기관 | 신청 사이트 |
|---|---|
| 한국수출입은행 (환율) | `https://www.koreaexim.go.kr` |
| 한국은행 ECOS (경제통계) | `https://ecos.bok.or.kr` |
| 오피넷 (유가) | `https://www.opinet.co.kr` |
| NAVER API HUB (검색) | `https://www.ncloud.com` |

사이트 개편에 따라 메뉴 이름은 다를 수 있습니다. 승인까지 시간이 걸리는 서비스도 있습니다.

### 15-3. STEP 2. `.env.dev` 에 키 적기

`wcps-api\.env.dev` 파일에 아래 변수를 넣습니다. `=` 앞뒤 공백과 따옴표는 넣지 않습니다.

```properties
# 공공데이터포털 키 (날씨·대기·증시·정책뉴스·실거래가·사업자 확인)
WCP_DATA_SERVICE_KEY=<Decoding 인증키>

# 서비스마다 키를 따로 쓸 때만 # 을 지우고 값을 넣습니다 (넣으면 위 키보다 우선)
# WCP_KMA_SERVICE_KEY=
# WCP_AIR_SERVICE_KEY=
# WCP_STOCK_SERVICE_KEY=
# WCP_POLICY_SERVICE_KEY=
# WCP_MOLIT_SERVICE_KEY=
# WCP_NTS_SERVICE_KEY=

# 기관별 키
WCP_EXIM_SERVICE_KEY=<키>
WCP_ECOS_SERVICE_KEY=<키>
WCP_OPINET_SERVICE_KEY=<키>
WCP_NAVER_CLIENT_ID=<ID>
WCP_NAVER_CLIENT_SECRET=<Secret>

# 위치·지도 (설정값 설명은 15-9)
WCP_VWORLD_SERVICE_KEY=<키>
WCP_VWORLD_DOMAIN=<브이월드에 등록한 서비스 URL>
WCP_ADDRESS_SEARCH_KEY=<행안부 주소 검색 승인키>
WCP_JUSO_COORD_KEY=<행안부 좌표제공 승인키>
```

> ⚠️ 개별 변수를 `WCP_NTS_SERVICE_KEY=` 처럼 **빈 값으로 두면** `WCP_DATA_SERVICE_KEY` 가 적용되지 않습니다. 줄을 지우거나 `#` 을 붙이세요.
> 같은 변수 줄이 이미 있으면 새로 추가하지 말고 그 줄을 고치세요.
> ⚠️ `.env.dev` 는 git 에 올리지 않습니다. 키를 README·메신저·커밋 메시지에 적지 마세요.

- `local` profile 은 `.env.dev` 를 읽지 않습니다. local 에서 쓰려면 [5-2](#5-2-설정-방법-택-1) 방법으로 환경변수를 지정합니다.
- 운영 서버는 `.env.dev` 대신 환경변수로 지정합니다.
- 폐쇄망이면 각 기관 도메인(`apis.data.go.kr`, `api.odcloud.kr`, `oapi.koreaexim.go.kr`, `ecos.bok.or.kr`, `www.opinet.co.kr`,
  `naverapihub.apigw.ntruss.com`, `api.vworld.kr`, `business.juso.go.kr`)의 HTTPS 외부 통신 허용을 먼저 요청해야 합니다.

### 15-4. STEP 3. 테이블 확인

| 환경 | 할 일 |
|---|---|
| local (H2) | 없음 (기동할 때 자동 생성) |
| 개발 DB `wcps` | 없음 (2026-12-30 적용 완료) |
| 그 밖의 기존 DB | `database\seed\CHANGESQL_2026-12.sql` 의 '홈 오늘의 정보 테이블 교체' → '홈 오늘의 정보 원천 8종' 섹션을 순서대로 실행 |

> ⚠️ '테이블 교체' 섹션에는 `DROP TABLE` 이 들어 있습니다. 실행 전에 대상 DB를 확인하고, 운영 DB는 DBA 승인 후 적용하세요.

확인 SQL입니다. 8건이 보이면 정상입니다.

```sql
SELECT info_code, source_nm, use_yn, fail_cnt FROM tb_info_source ORDER BY info_code;
```

### 15-5. STEP 4. 서버 실행

```bat
cd C:\web-dev\wcps\wcps-api
run-dev.cmd
```

- 켜지고 **30초 뒤 한 번** 수집하고, 그 뒤에는 **매시 10분**에 수집합니다.
- 키를 바꾸면 서버를 **다시 시작**해야 적용됩니다.
- 콘솔의 `[InfoCollect] OIL 실패: HTTP 401` 같은 줄은 그 원천만 실패했다는 뜻입니다. 키와 주소는 로그에 남지 않습니다.

### 15-6. STEP 5. 확인

**① 화면에서** — 웹(`http://localhost/wcps/`)에 일반사용자로 로그인합니다.

| 위치 | 확인할 것 |
|---|---|
| 홈 위쪽 | 오늘 날씨, 환율 |
| 홈 '오늘의 정보' 탭 | 날씨·대기 / 환율·증시·유가 / 정책뉴스 / 부동산·네이버 검색 |

**② API에서** — 로그인한 **같은 브라우저**의 주소창에 입력합니다.

| 주소 (`http://localhost/wcps` 뒤에 붙임) | 내용 |
|---|---|
| `/api/portal/info/weather` | 오늘 날씨·미세먼지 |
| `/api/portal/info/exchange-rates?cur_units=USD,EUR` | 오늘 환율(원) |
| `/api/portal/info/summary` | 오늘의 정보 전체 (원천 코드별) |
| `/api/portal/info/search?type=news&q=연말정산` | 네이버 검색 (`type`: news, blog, webkr, kin / 검색어 2~50자) |

`status` 값의 뜻은 다음과 같습니다.

| status | 의미 |
|---|---|
| `OK` | 정상 |
| `DELAYED` | 수집이 늦거나 마지막 수집이 실패함. **마지막 값과 기준 시각(`base_at`)** 을 보여 줌 |
| `EMPTY` | 저장된 값이 없음 (키 없음 또는 수집 전) |
| `ERROR` | 값 없이 수집만 실패함 (`summary` 에서만) |

**③ 거래처 사업자 진위확인** — 거래처 화면의 버튼은 **아직 없습니다**. 로그인한 웹 화면에서 `F12` → Console 에 입력해 확인합니다.

```js
const token = decodeURIComponent(document.cookie.match(/XSRF-TOKEN=([^;]+)/)[1])
const call = async (path, body) => (await fetch('/wcps/api/com/partners/biz-check/' + path, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': token },
  body: JSON.stringify(body),
})).json()

await call('status', { biz_reg_no: '<사업자번호 10자리>' })
await call('verify', { biz_reg_no: '<사업자번호 10자리>', open_dt: '<개업일 YYYYMMDD>', ceo_nm: '<대표자명>' })
```

| 응답 항목 | 의미 |
|---|---|
| `matched` | 진위확인 일치 여부 (상태조회는 `null`) |
| `status_code` | `01` 계속사업자, `02` 휴업, `03` 폐업, 빈 값은 국세청에 없는 번호 |
| `status`, `tax_type` | 국세청이 알려 준 상태·과세유형 글자 |

> ⚠️ 사업자번호·대표자명·개업일은 **실제 국세청으로 전송**됩니다. 저장하거나 로그에 남기지 않으며, 테스트에도 확인 권한이 있는 정보만 쓰세요.

### 15-7. 끄기와 다시 켜기

```sql
UPDATE tb_info_source SET use_yn = 'N' WHERE info_code = 'STOCK';   -- 끄기
UPDATE tb_info_source SET use_yn = 'Y' WHERE info_code = 'STOCK';   -- 다시 켜기
```

- 사업자 확인과 네이버 검색은 키를 지우고 서버를 다시 시작하면 꺼집니다.
- 기준 사업장(날씨 격자 `nx`·`ny`, 대기 측정소 `station`, 실거래 지역 `lawd-cd`)은
  `src/main/resources/application-openapi.yml` 의 `site` 에서 바꿉니다. 현재 값은 본사(서울) 중구입니다.

### 15-8. 문제가 생기면

| 증상 | 원인 | 조치 |
|---|---|---|
| '아직 받은 값이 없습니다' | 키가 비었거나 수집 전 | 변수 이름 확인, 서버 재시작 30초 뒤 새로고침 |
| '정보를 불러오지 못했습니다' | 수집 실패 (`fail_cnt` 증가) | 콘솔의 `[InfoCollect]` 줄 확인 |
| `HTTP 401`·`403`, '응답 해석 실패' | 활용신청·승인 전, 키 종류 오류 | 승인 상태와 Decoding 키 여부 확인 |
| `HTTP 404` | 기관이 서비스 주소를 바꿈 | 활용신청 화면의 주소를 `application-openapi.yml` 의 `url` 에 반영 |
| '통신 실패' | 방화벽·프록시 | 기관 도메인 HTTPS 허용 요청 |
| 환율 날짜가 어제 | 비영업일·고시 전 | 정상 (직전 고시일 값을 날짜와 함께 표시) |
| 사업자 확인이 `INFO_503` | 국세청 키 없음·한도 초과·통신 | `WCP_NTS_SERVICE_KEY` 와 활용신청 확인 |
| 사업자 확인이 `COM_400` | 사업자번호 검증번호 오류, 날짜 형식 오류 | 10자리 번호와 `YYYYMMDD` 확인 |

> 💡 2026-12-30 기준으로 **실제 기관 API 호출은 확인하지 않았습니다.** 키를 받은 뒤 응답 값이 화면에 맞게 나오는지 확인하세요.

### 15-9. 내 위치와 주소 좌표

| 기능 | API | `.env.dev` 키 |
|---|---|---|
| 내 위치의 시·구 이름 | `POST /api/portal/info/my-location` `{"lat":37.498,"lon":127.028}` | `WCP_VWORLD_SERVICE_KEY` (vworld.kr) |
| 도로명주소의 건물 좌표 | `POST /api/portal/info/address-coordinate` `{"keyword":"도로명주소"}` | `WCP_ADDRESS_SEARCH_KEY`(검색 API), `WCP_JUSO_COORD_KEY`(좌표제공 API) |

**위치·지도 API 설정** (`.env.dev`, `integration/publicdata` 의 `MapSearchService`·`AddressCoordService` 가 적용)

| 변수 | 기본값 | 뜻 |
|---|---|---|
| `WCP_MAP_SEARCH_PROVIDER` | `vworld` | 지역 이름·기준 위치·경계 제공처. `vworld` 만 구현 |
| `WCP_COORD_API_PROVIDER` | `juso_coord` | 주소→좌표 제공처. `juso_coord`, `vworld_geocoder`(위도·경도만) |
| `WCP_MAP_API_ENABLED` / `WCP_COORD_API_ENABLED` | `true` | `false` 면 호출하지 않고 `UNAVAILABLE` |
| `WCP_MAP_API_TIMEOUT_MS` / `WCP_COORD_API_TIMEOUT_MS` | `5000` | 1회 호출 제한 시간(실패 시 1회 재시도) |
| `WCP_MAP_CACHE_ENABLED` / `WCP_MAP_CACHE_TTL_SECONDS` | `false` / `300` | 성공 결과를 메모리에만 보관. 브이월드 약관은 실시간 사용을 요구하므로 켜기 전에 확인 |

- `.env.dev` 의 값 뒤에 `# 설명` 을 붙이지 않습니다. 설명까지 값으로 읽힙니다.
- 행안부 승인키는 business.juso.go.kr 에서 API 마다 따로 신청합니다. 좌표 조회에는 두 키가 모두 필요합니다.
- 응답의 `x`, `y` 는 UTM-K(EPSG:5179), `lat`, `lon` 은 지도 표시용 WGS84 변환값입니다.
- 두 API 는 로그인과 CSRF 토큰이 필요하고, 좌표·주소는 DB 에 저장하지 않습니다.
- 홈 화면의 위치 조회는 HTTPS 또는 `localhost` 에서만 동작하며, 웹 서버의 `Permissions-Policy` 가 `geolocation=(self)` 를 허용해야 합니다.
