package com.ruda.wcp.global.util;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.ContentDisposition;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.SecureFileUtils
 * 프로그램 목적: 파일 업로드·다운로드의 보안 처리(확장자 화이트리스트, UUID 저장명, 경로 조작 차단, 다운로드 헤더)를 공통 제공한다.
 *  - 업무 설명: 허용 확장자·크기는 파일 정책(tb_file_policy)에서 읽어 넘긴다. 다운로드는 파일 ID 로만 조회하고 경로를 입력받지 않는다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 확장자 검사·UUID 저장명  2) 기준 폴더 밖 경로 차단  3) 파일명 정리·Content-Disposition
 * 코딩 순서 : ① 확장자 추출(소문자) → ② 화이트리스트 비교 → ③ 경로 정규화 후 기준 폴더 확인
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
/**
 * 파일 업로드·다운로드 보안 유틸 (확장자 화이트리스트, 저장명 UUID, 경로 조작 차단, 한글 파일명 다운로드).
 * <pre>
 * isAllowedExtension("보고서.PDF", Set.of("pdf", "xlsx"))  → true
 * createStoredFileName("보고서.pdf")                         → "3f2a…-….pdf"
 * resolveUnder(baseDir, "2026/11/uuid.pdf")                  → baseDir 밖이면 IllegalArgumentException
 * sanitizeFileName("../a<b>.txt")                            → "a_b_.txt"
 * attachmentHeader("보고서.pdf")                             → Content-Disposition 값 (RFC 5987, UTF-8)
 * </pre>
 * 허용 확장자·최대 크기는 파일 정책(tb_file_policy)에서 읽어 넘긴다. 다운로드는 파일 ID 로만 조회하고 경로를 입력받지 않는다.
 */
public final class SecureFileUtils {

    private static final int MAX_FILE_NAME_LENGTH = 255;
    /** Windows·Unix 금지 문자와 제어 문자 */
    private static final Pattern UNSAFE_CHARS = Pattern.compile("[\\\\/:*?\"<>|\\p{Cntrl}]");
    private static final char REPLACEMENT = '_';

    private SecureFileUtils() {
    }

    /** 소문자 확장자 (없으면 ""). 경로 구분자가 섞여 있어도 파일명 부분만 본다. */
    public static String getExtension(String fileName) {
        if (StringUtils.isBlank(fileName) || fileName.indexOf('\0') >= 0) {
            return "";
        }
        return FilenameUtils.getExtension(FilenameUtils.getName(fileName)).toLowerCase(Locale.ROOT);
    }

    /** 확장자가 화이트리스트(소문자)에 있는지. NULL 바이트가 있거나 확장자가 없으면 false. */
    public static boolean isAllowedExtension(String fileName, Set<String> allowedExtensions) {
        String extension = getExtension(fileName);
        return !extension.isEmpty() && allowedExtensions != null && allowedExtensions.contains(extension);
    }

    /** 저장용 파일명: UUID + 원본 확장자. 원본 파일명은 DB 에만 저장한다. */
    public static String createStoredFileName(String originalFileName) {
        String extension = getExtension(originalFileName);
        String uuid = UUID.randomUUID().toString();
        return extension.isEmpty() ? uuid : uuid + "." + extension;
    }

    /** baseDir 아래 경로로 해석한다. ../ 등으로 baseDir 을 벗어나면 IllegalArgumentException. */
    public static Path resolveUnder(Path baseDir, String relativePath) {
        if (StringUtils.isBlank(relativePath) || relativePath.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("파일 경로가 올바르지 않습니다.");
        }
        Path base = baseDir.toAbsolutePath().normalize();
        Path resolved = base.resolve(relativePath).normalize();
        if (!resolved.startsWith(base) || resolved.equals(base)) {
            throw new IllegalArgumentException("허용되지 않은 파일 경로입니다.");
        }
        return resolved;
    }

    /** 원본 파일명 정리: 경로 제거, 금지·제어 문자 치환, 최대 255자. 빈 값이면 "file". */
    public static String sanitizeFileName(String fileName) {
        String name = StringUtils.isBlank(fileName) ? "" : FilenameUtils.getName(fileName.replace('\0', REPLACEMENT));
        name = UNSAFE_CHARS.matcher(name).replaceAll(String.valueOf(REPLACEMENT)).trim();
        if (name.isEmpty() || ".".equals(name) || "..".equals(name)) {
            return "file";
        }
        return StringUtils.left(name, MAX_FILE_NAME_LENGTH);
    }

    /** 다운로드 Content-Disposition 헤더 값 (한글 파일명 깨짐 방지, 헤더 인젝션 방지). */
    public static String attachmentHeader(String fileName) {
        return ContentDisposition.attachment()
                .filename(sanitizeFileName(fileName), StandardCharsets.UTF_8)
                .build()
                .toString();
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 1) 확장자 검사·UUID 저장명  2) 기준 폴더 밖 경로 차단  3) 파일명 정리·Content-Disposition
 * - 데이터 흐름 : 업로드: 원본명 → 확장자 검사 → UUID 저장 / 다운로드: ID → 저장 경로 → resolveUnder → 응답 헤더.
 * - 개선 포인트 : 실제 파일 내용(매직 넘버) 검사는 파일 모듈에서 추가 검토한다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 경로 조작(Path Traversal) : ../ 를 넣어 다른 폴더 파일을 읽는 공격. normalize 후 기준 폴더 아래인지 확인해 막는다.
 * 2) 화이트리스트 : 금지 목록(jsp, exe ...)은 빠뜨리기 쉽다. 허용할 확장자만 나열하는 방식이 안전하다.
 * ============================================================================
 */
