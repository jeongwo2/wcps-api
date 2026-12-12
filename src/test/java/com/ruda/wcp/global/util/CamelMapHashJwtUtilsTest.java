package com.ruda.wcp.global.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.ruda.wcp.global.util.JwtTokenUtils.TokenStatus;

/** CamelHashMap·HashUtils·JwtTokenUtils 검증. */
class CamelMapHashJwtUtilsTest {

    /** 테스트 전용 난수 비밀키 (운영 키는 환경변수로 주입) */
    private static final String SECRET = SecureRandomUtils.urlSafeToken(32);

    @Test
    @DisplayName("CamelHashMap: 저장 키 camelCase, snake·camel 양방향 조회, 타입 변환")
    void camelHashMap() {
        CamelHashMap map = new CamelHashMap();
        map.put("USER_NM", "홍길동");
        map.put("login_cnt", "1,200");
        map.put("CNT", 3);
        map.put("userName", "camel");
        map.put("USE_YN", "Y");
        map.put("AMT", "12.5");

        assertThat(map).containsOnlyKeys("userNm", "loginCnt", "cnt", "userName", "useYn", "amt");
        assertThat(map.getString("userNm")).isEqualTo("홍길동");
        assertThat(map.getString("USER_NM")).isEqualTo("홍길동");
        assertThat(map.getString("NONE", "-")).isEqualTo("-");
        assertThat(map.getLong("LOGIN_CNT")).isEqualTo(1200L);
        assertThat(map.getInteger("cnt")).isEqualTo(3);
        assertThat(map.getLong("amt")).isNull();
        assertThat(map.getLong("amt", -1L)).isEqualTo(-1L);
        assertThat(map.getBigDecimal("AMT")).isEqualByComparingTo("12.5");
        assertThat(map.getBoolean("use_yn")).isTrue();
        assertThat(map.getBoolean("none")).isNull();
        assertThat(map.containsKey("user_nm")).isTrue();
        assertThat(map.getOrDefault("NONE_KEY", "d")).isEqualTo("d");
        assertThat(map.remove("USER_NM")).isEqualTo("홍길동");

        Map<String, Object> source = new LinkedHashMap<>();
        source.put("DEPT_ID", 100L);
        CamelHashMap copied = CamelHashMap.from(source).set("use_yn", "N");
        assertThat(copied).containsEntry("deptId", 100L).containsEntry("useYn", "N");
        copied.putIfAbsent("DEPT_ID", 200L);
        assertThat(copied.getLong("deptId")).isEqualTo(100L);
    }

    @Test
    @DisplayName("HashUtils: 바이트·문자열·파일 SHA-256, 검증(대소문자 무시)")
    void hash(@TempDir Path dir) throws IOException {
        String abcHash = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
        assertThat(HashUtils.sha256Hex("abc")).isEqualTo(abcHash);
        assertThat(HashUtils.sha256Hex("abc".getBytes(StandardCharsets.UTF_8))).isEqualTo(abcHash);
        assertThat(HashUtils.sha256Hex((byte[]) null)).isEqualTo(HashUtils.sha256Hex(""));
        assertThat(CryptoUtils.sha256Hex("abc")).isEqualTo(abcHash);

        Path file = Files.writeString(dir.resolve("a.txt"), "abc");
        assertThat(HashUtils.sha256Hex(file)).isEqualTo(abcHash);
        assertThat(HashUtils.verify(file, abcHash.toUpperCase())).isTrue();
        assertThat(HashUtils.verify("abd".getBytes(StandardCharsets.UTF_8), abcHash)).isFalse();
        assertThat(HashUtils.verify(new byte[0], null)).isFalse();
        assertThatThrownBy(() -> HashUtils.sha256Hex(dir.resolve("none.txt"))).isInstanceOf(IOException.class);
    }

    @Test
    @DisplayName("JWT: 생성·검증·subject, 만료/위조/서명 없음 구분, 약한 키 거부")
    void jwt() {
        String token = JwtTokenUtils.createToken(SECRET, "admin", Map.of("role", "ADMIN"), 60_000);

        assertThat(JwtTokenUtils.validate(SECRET, token)).isEqualTo(TokenStatus.VALID);
        assertThat(JwtTokenUtils.validateToken(SECRET, token)).isTrue();
        assertThat(JwtTokenUtils.getSubject(SECRET, token)).isEqualTo("admin");
        assertThat(JwtTokenUtils.parseClaims(SECRET, token).get("role")).isEqualTo("ADMIN");

        String expired = JwtTokenUtils.createToken(SECRET, "admin", 1);
        sleepQuietly();
        assertThat(JwtTokenUtils.validate(SECRET, expired)).isEqualTo(TokenStatus.EXPIRED);

        String otherSecret = SecureRandomUtils.urlSafeToken(32);
        assertThat(JwtTokenUtils.validate(otherSecret, token)).isEqualTo(TokenStatus.INVALID);
        assertThat(JwtTokenUtils.validate(SECRET, "abc.def.ghi")).isEqualTo(TokenStatus.INVALID);
        assertThat(JwtTokenUtils.validate(SECRET, null)).isEqualTo(TokenStatus.INVALID);

        // 서명 없는 토큰(alg=none) 위조 시도
        String[] parts = token.split("\\.");
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String noneHeader = encoder.encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8));
        assertThat(JwtTokenUtils.validate(SECRET, noneHeader + "." + parts[1] + ".")).isEqualTo(TokenStatus.INVALID);

        assertThatThrownBy(() -> JwtTokenUtils.createToken("short-secret", "admin", 60_000))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> JwtTokenUtils.validate("short-secret", token))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> JwtTokenUtils.createToken(SECRET, "admin", 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("StringUtils.snakeToCamel: 이미 camelCase 면 유지, 대문자 단일 단어는 소문자")
    void snakeToCamel() {
        assertThat(StringUtils.snakeToCamel("USER_LOGIN_ID")).isEqualTo("userLoginId");
        assertThat(StringUtils.snakeToCamel("userName")).isEqualTo("userName");
        assertThat(StringUtils.snakeToCamel("CNT")).isEqualTo("cnt");
        assertThat(StringUtils.snakeToCamel("cnt")).isEqualTo("cnt");
    }

    @Test
    @DisplayName("UploadPathUtils: 루트 해석, 날짜 폴더 저장 경로, 상대경로 ↔ 실제 경로, 루트 밖 거부")
    void uploadPath(@TempDir Path base) {
        Path root = UploadPathUtils.resolveUploadRoot("data/../uploads", base.toString());
        assertThat(root).isEqualTo(base.resolve("uploads").toAbsolutePath().normalize());
        assertThat(UploadPathUtils.resolveUploadRoot(base.toString(), "ignored")).isEqualTo(base.toAbsolutePath());
        assertThatThrownBy(() -> UploadPathUtils.resolveUploadRoot(" ", null))
                .isInstanceOf(IllegalArgumentException.class);

        String stored = UploadPathUtils.newStoredPath("보고서.PDF", java.time.LocalDate.of(2026, 3, 5));
        assertThat(stored).matches("^2026/03/[0-9a-f-]{36}\\.pdf$");

        Path real = UploadPathUtils.toRealPath(root, stored);
        assertThat(real.startsWith(root)).isTrue();
        assertThat(UploadPathUtils.toStoredPath(root, real)).isEqualTo(stored);

        assertThatThrownBy(() -> UploadPathUtils.toStoredPath(root, base.resolve("other.pdf")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> UploadPathUtils.toStoredPath(root, root))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> UploadPathUtils.toRealPath(root, "../secret.txt"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("CamelHashMap: 드라이버별 반환 타입(BigInteger, Timestamp, java.sql.Date, 문자열) 변환")
    void camelHashMapDriverTypes() {
        java.time.LocalDateTime dateTime = java.time.LocalDateTime.of(2026, 11, 11, 9, 30, 15);
        CamelHashMap row = new CamelHashMap()
                .set("MENU_ID", new java.math.BigInteger("10001"))
                .set("CREATED_AT", java.sql.Timestamp.valueOf(dateTime))
                .set("UPDATED_AT", dateTime)
                .set("BASE_DE", java.sql.Date.valueOf("2026-11-11"))
                .set("REG_DT", "20261111093015")
                .set("BAD_DT", "not-date");

        assertThat(row.getLong("menuId")).isEqualTo(10001L);
        assertThat(row.getLocalDateTime("createdAt")).isEqualTo(dateTime);
        assertThat(row.getLocalDateTime("updated_at")).isEqualTo(dateTime);
        assertThat(row.getLocalDateTime("baseDe")).isEqualTo(java.time.LocalDateTime.of(2026, 11, 11, 0, 0));
        assertThat(row.getLocalDate("baseDe")).isEqualTo(java.time.LocalDate.of(2026, 11, 11));
        assertThat(row.getLocalDate("createdAt")).isEqualTo(java.time.LocalDate.of(2026, 11, 11));
        assertThat(row.getLocalDateTime("regDt")).isEqualTo(dateTime);
        assertThat(row.getLocalDateTime("badDt")).isNull();
        assertThat(row.getLocalDate("none")).isNull();
    }

    @Test
    @DisplayName("ListUtils.hasDuplicates: 중복 여부 (null·빈 목록은 false)")
    void hasDuplicates() {
        assertThat(ListUtils.hasDuplicates(java.util.List.of(1L, 2L, 3L))).isFalse();
        assertThat(ListUtils.hasDuplicates(java.util.List.of(1L, 2L, 1L))).isTrue();
        assertThat(ListUtils.hasDuplicates(java.util.List.of())).isFalse();
        assertThat(ListUtils.hasDuplicates(null)).isFalse();
    }

    private static void sleepQuietly() {
        try {
            Thread.sleep(1_100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
