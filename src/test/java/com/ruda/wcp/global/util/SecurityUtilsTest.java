package com.ruda.wcp.global.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockHttpServletRequest;

import com.ruda.wcp.global.util.ExcelUtils.ExcelColumn;

/** 보안 난수·암호·파일·요청·엑셀·마스킹 유틸 검증. */
class SecurityUtilsTest {

    private static final byte[] KEY = SecureRandomUtils.randomBytes(32);

    @Test
    @DisplayName("난수: 인증번호·임시 비밀번호 구성, 길이 범위")
    void secureRandom() {
        assertThat(SecureRandomUtils.numericCode(6)).matches("^\\d{6}$");
        assertThat(SecureRandomUtils.temporaryPassword(12)).hasSize(12)
                .matches(".*[A-Z].*").matches(".*[a-z].*").matches(".*\\d.*").matches(".*[!@#$%^&*].*");
        assertThat(SecureRandomUtils.urlSafeToken(32)).matches("^[A-Za-z0-9_-]{43}$");
        assertThat(SecureRandomUtils.randomHex(16)).hasSize(32);
        assertThatThrownBy(() -> SecureRandomUtils.temporaryPassword(7)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("암호: SHA-256, HMAC, AES-GCM 왕복·위변조 탐지·IV 랜덤")
    void crypto() {
        assertThat(CryptoUtils.sha256Hex("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(CryptoUtils.hmacSha256Hex(KEY, "data")).hasSize(64);
        assertThat(CryptoUtils.constantTimeEquals("a", "a")).isTrue();
        assertThat(CryptoUtils.constantTimeEquals("a", null)).isFalse();

        String plain = "홍길동 010-1234-5678";
        String encrypted = CryptoUtils.encryptAes(KEY, plain);
        assertThat(encrypted).isNotEqualTo(CryptoUtils.encryptAes(KEY, plain));
        assertThat(CryptoUtils.decryptAes(KEY, encrypted)).isEqualTo(plain);

        char[] tampered = encrypted.toCharArray();
        tampered[20] = tampered[20] == 'A' ? 'B' : 'A';
        String tamperedText = new String(tampered);
        byte[] otherKey = SecureRandomUtils.randomBytes(32);
        assertThatThrownBy(() -> CryptoUtils.decryptAes(KEY, tamperedText))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CryptoUtils.decryptAes(otherKey, encrypted))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CryptoUtils.encryptAes(new byte[16], "x"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CryptoUtils.decryptAes(KEY, "!!not-base64"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("파일: 확장자 화이트리스트, UUID 저장명, 경로 조작 차단, 파일명 정리")
    void secureFile(@TempDir Path baseDir) {
        Set<String> allowed = Set.of("pdf", "xlsx");
        assertThat(SecureFileUtils.isAllowedExtension("보고서.PDF", allowed)).isTrue();
        assertThat(SecureFileUtils.isAllowedExtension("shell.jsp", allowed)).isFalse();
        assertThat(SecureFileUtils.isAllowedExtension("a.jsp\0.pdf", allowed)).isFalse();
        assertThat(SecureFileUtils.isAllowedExtension("noext", allowed)).isFalse();
        assertThat(SecureFileUtils.createStoredFileName("보고서.pdf")).matches("^[0-9a-f-]{36}\\.pdf$");

        assertThat(SecureFileUtils.resolveUnder(baseDir, "2026/11/a.pdf").startsWith(baseDir.toAbsolutePath())).isTrue();
        assertThatThrownBy(() -> SecureFileUtils.resolveUnder(baseDir, "../../etc/passwd"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SecureFileUtils.resolveUnder(baseDir, "."))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(SecureFileUtils.sanitizeFileName("../a<b>.txt")).isEqualTo("a_b_.txt");
        assertThat(SecureFileUtils.sanitizeFileName("..")).isEqualTo("file");
        assertThat(SecureFileUtils.attachmentHeader("보고서\r\n.pdf"))
                .startsWith("attachment;").contains("filename*=UTF-8''").doesNotContain("\r", "\n");
    }

    @Test
    @DisplayName("요청: IP(X-Forwarded-For 무시, 루프백 통일), User-Agent 제어문자 제거·길이 제한, AJAX")
    void webRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("0:0:0:0:0:0:0:1");
        request.addHeader("X-Forwarded-For", "1.2.3.4");
        request.addHeader("User-Agent", "Mozilla\r\nInjected" + "x".repeat(600));
        request.addHeader("X-Requested-With", "XMLHttpRequest");

        assertThat(WebRequestUtils.getClientIp(request)).isEqualTo("127.0.0.1");
        assertThat(WebRequestUtils.getUserAgent(request)).hasSize(500).doesNotContain("\r", "\n");
        assertThat(WebRequestUtils.isAjax(request)).isTrue();
    }

    @Test
    @DisplayName("엑셀: 헤더·타입별 값 기록, 수식 문자열은 문자 셀")
    void excel() throws Exception {
        record Item(String name, Long amount, LocalDate date) {
        }
        List<ExcelColumn<Item>> columns = List.of(
                new ExcelColumn<>("이름", Item::name),
                new ExcelColumn<>("금액", Item::amount),
                new ExcelColumn<>("일자", Item::date));
        List<Item> rows = List.of(new Item("=1+1", 1000L, LocalDate.of(2026, 11, 11)), new Item(null, null, null));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ExcelUtils.write(out, "목록/시트", columns, rows);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(out.toByteArray()))) {
            Sheet sheet = workbook.getSheetAt(0);
            assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).isEqualTo("이름");
            assertThat(sheet.getRow(1).getCell(0).getStringCellValue()).isEqualTo("=1+1");
            assertThat(sheet.getRow(1).getCell(1).getNumericCellValue()).isEqualTo(1000d);
            assertThat(sheet.getRow(1).getCell(2).getStringCellValue()).isEqualTo("2026-11-11");
            assertThat(sheet.getLastRowNum()).isEqualTo(2);
        }
    }

    @Test
    @DisplayName("마스킹: 주민번호·카드번호·IP")
    void masking() {
        assertThat(MaskingUtils.maskResidentNo("9001011234567")).isEqualTo("900101-1******");
        assertThat(MaskingUtils.maskResidentNo("abc")).isEqualTo("****");
        assertThat(MaskingUtils.maskCardNo("1234-5678-1234-5678")).isEqualTo("1234-****-****-5678");
        assertThat(MaskingUtils.maskIp("192.168.0.10")).isEqualTo("192.168.0.***");
        assertThat(MaskingUtils.maskIp("2001:db8::1")).isEqualTo("2001:db8::****");
        assertThat(MaskingUtils.maskIp(null)).isNull();
    }
}
