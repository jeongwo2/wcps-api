package com.ruda.wcp.global.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.HashUtils
 * 프로그램 목적: 파일·바이트·문자열의 SHA-256 해시를 계산·검증해, 저장·전송된 내용이 바뀌지 않았는지(무결성) 확인한다.
 *  - 업무 설명: 첨부파일 업로드 시 해시 저장 → 다운로드·연계 시 다시 계산해 비교. 같은 파일 중복 저장 판단에도 쓴다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 바이트·문자열 해시  2) 대용량 파일 스트리밍 해시  3) 기대 해시와 안전 비교(verify)
 * 코딩 순서 : ① MessageDigest(SHA-256) 생성 → ② 데이터 입력(파일은 8KB 씩) → ③ 16진수 변환 → ④ 비교는 상수 시간
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성 (ACRS HashUtil 이관: calculateSHA256 → sha256Hex, verifySHA256 → verify)
 * ============================================================================
 * [사용 금지] 비밀번호 저장 → PasswordEncoder(BCrypt), 위변조 방지 서명 → CryptoUtils.hmacSha256Hex (키가 필요)
 * MD5·SHA-1 은 KISA 금지 알고리즘이므로 추가하지 않는다.
 */
public final class HashUtils {

    private static final String SHA_256 = "SHA-256";
    private static final int BUFFER_SIZE = 8192;

    private HashUtils() {
    }

    /**
     * 메소드명 : sha256Hex
     * 하는 일  : 바이트 배열의 SHA-256 해시 (64자리 소문자 16진수)
     * @param content 대상 바이트 (null 은 빈 배열로 계산)
     * @return 64자리 16진수 문자열
     */
    public static String sha256Hex(byte[] content) {
        return HexFormat.of().formatHex(newDigest().digest(content == null ? new byte[0] : content));
    }

    /**
     * 메소드명 : sha256Hex
     * 하는 일  : 문자열(UTF-8)의 SHA-256 해시
     * @param value 대상 문자열 (null 은 빈 문자열로 계산)
     * @return 64자리 16진수 문자열
     */
    public static String sha256Hex(String value) {
        return sha256Hex(value == null ? new byte[0] : value.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 메소드명 : sha256Hex
     * 하는 일  : 파일 전체를 8KB 씩 읽어 SHA-256 해시 계산 (큰 파일도 메모리를 적게 사용)
     * @param filePath 대상 파일 경로
     * @return 64자리 16진수 문자열
     * @throws IOException 파일이 없거나 읽기 실패
     * <pre>
     *  [사용처] 첨부파일 저장·다운로드 무결성 확인
     * </pre>
     */
    // [주의] 사용자 입력으로 만든 경로를 그대로 넘기지 않는다 → SecureFileUtils.resolveUnder(저장 루트, 상대경로) 로 검증한 경로만 사용
    public static String sha256Hex(Path filePath) throws IOException {
        MessageDigest digest = newDigest();
        // try-with-resources: 블록이 끝나면 예외가 나도 스트림을 자동으로 닫는다 (파일 핸들 누수 방지)
        try (InputStream inputStream = Files.newInputStream(filePath.toRealPath())) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = inputStream.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    /**
     * 메소드명 : verify
     * 하는 일  : 바이트의 해시가 기대 해시와 같은지 확인 (대소문자 무시, 상수 시간 비교)
     * @param content      대상 바이트
     * @param expectedHash 저장해 둔 16진수 해시 (null 이면 false)
     * @return 일치하면 true
     */
    public static boolean verify(byte[] content, String expectedHash) {
        return matches(sha256Hex(content), expectedHash);
    }

    /**
     * 메소드명 : verify
     * 하는 일  : 파일의 해시가 기대 해시와 같은지 확인
     * @param filePath     대상 파일 경로 (검증된 경로)
     * @param expectedHash 저장해 둔 16진수 해시
     * @return 일치하면 true
     * @throws IOException 파일 읽기 실패
     */
    public static boolean verify(Path filePath, String expectedHash) throws IOException {
        return matches(sha256Hex(filePath), expectedHash);
    }

    private static boolean matches(String actualHash, String expectedHash) {
        if (expectedHash == null) {
            return false;
        }
        // String.equals 는 앞에서부터 다른 글자가 나오면 바로 끝나서 비교 시간으로 값을 추측당할 수 있다 → 상수 시간 비교
        return MessageDigest.isEqual(actualHash.getBytes(StandardCharsets.US_ASCII),
                expectedHash.trim().toLowerCase().getBytes(StandardCharsets.US_ASCII));
    }

    private static MessageDigest newDigest() {
        try {
            // MessageDigest 는 스레드 안전하지 않으므로 호출마다 새로 만든다
            return MessageDigest.getInstance(SHA_256);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 은 모든 Java 에 기본 포함 → 발생하면 JVM 설정 오류
            throw new IllegalStateException("해시 알고리즘을 사용할 수 없습니다.", e);
        }
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : SHA-256 해시 계산(바이트·문자열·파일)과 검증. 데이터 흐름: 데이터 → MessageDigest → 32바이트 → 16진수 64자.
 * - 개선 포인트(ACRS 원본 대비) : 16진수 변환을 HexFormat 으로 대체, 비교를 상수 시간으로 변경,
 *   바이트 해시의 불필요한 IOException 제거, NoSuchAlgorithmException 은 IllegalStateException 으로 통일.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 해시 : 같은 입력이면 항상 같은 값, 1바이트만 달라도 완전히 다른 값이 나온다. 원문으로 되돌릴 수 없어 "변경 여부 확인"에 쓴다.
 * 2) try-with-resources : try ( ... ) 안에서 연 스트림은 자동으로 닫힌다. close() 누락으로 파일이 잠기거나 서버 자원이 고갈되는 것을 막는다.
 * ============================================================================
 */
