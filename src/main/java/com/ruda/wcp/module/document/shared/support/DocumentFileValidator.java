package com.ruda.wcp.module.document.shared.support;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.SecureFileUtils;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.document.shared.support.DocumentFileValidator
 * 프로그램 목적: 업로드 파일의 이름·크기·실제 형식(파일 서명)을 검사해 안전한 파일만 저장되게 한다.
 *  - 업무 설명: 브라우저가 보낸 Content-Type 은 위조할 수 있으므로 파일 앞부분(매직 넘버)과 압축 구조로 형식을 직접 확인한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 파일명 검증  2) 크기 검증 후 바이트 읽기  3) 확장자별 서명 검사 후 MIME 결정
 * 코딩 순서 : ① 이름 검증 → ② 크기 검증·읽기 → ③ 확장자별 서명 검사 → ④ MIME 문자열 반환
 *  - 책임      : 문서 파일 검증 규칙의 단일 위치 (저장·권한은 다루지 않는다)
 *  - 허용 의존 : global(exception·util) / 다른 module 참조 금지
 *  - 사용처    : SharedDocumentService.upload, SharedDocumentService.replace
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    SharedDocumentService 에서 파일 검증 로직 분리 (동작 변경 없음)
 * ============================================================================
 */
@Component // 검증 규칙 Bean → SharedDocumentService 가 생성자 주입으로 사용
public class DocumentFileValidator {

    /** 업로드 최대 크기 (10MB). */
    private static final long MAX_SIZE = 10L * 1024 * 1024;
    /** 파일명 최대 글자 수 (DB 컬럼 길이와 일치). */
    private static final int MAX_NAME_LENGTH = 100;
    /** 허용 확장자. 늘릴 때는 아래 detectMime 의 서명 검사도 함께 추가한다. */
    private static final Set<String> EXTENSIONS = Set.of("pdf", "docx", "xlsx", "pptx", "hwp", "txt", "png", "jpg");
    /** 압축 폭탄 방어: 압축 항목 수·해제 후 총 크기 상한. */
    private static final int MAX_ZIP_ENTRIES = 1000;
    private static final long MAX_ZIP_TOTAL_BYTES = 50L * 1024 * 1024;
    /** HWP 는 앞 1MB 안에서 문서 식별 문자열을 찾는다. */
    private static final int HWP_SCAN_BYTES = 1024 * 1024;

    private static final byte[] PNG_SIGNATURE = {(byte) 137, 80, 78, 71, 13, 10, 26, 10};
    private static final byte[] JPG_SIGNATURE = {(byte) 255, (byte) 216, (byte) 255};
    private static final byte[] HWP_SIGNATURE = {(byte) 208, (byte) 207, 17, (byte) 224, (byte) 161, (byte) 177, 26, (byte) 225};

    /**
     * 메소드명 : validateName
     * 하는 일  : 파일명 길이·경로 문자·앞뒤 공백·허용 확장자를 검사한다.
     * @param name 업로드 원본 파일명
     * @throws BusinessException COM_400 규칙 위반
     */
    public void validateName(String name) {
        if (name == null || name.isBlank() || name.codePointCount(0, name.length()) > MAX_NAME_LENGTH
                || !name.equals(SecureFileUtils.sanitizeFileName(name))   // 경로 구분자·제어문자가 있으면 정제 결과와 달라진다
                || !name.equals(name.trim())
                || !SecureFileUtils.isAllowedExtension(name, EXTENSIONS)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    /**
     * 메소드명 : readContent
     * 하는 일  : 빈 파일·크기 초과를 거부하고 파일 바이트를 읽는다.
     * @throws BusinessException COM_400 비었거나 10MB 초과, COM_500 읽기 실패
     */
    public byte[] readContent(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_SIZE) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new BusinessException(CommonErrorCode.INTERNAL_ERROR);
        }
    }

    /**
     * 메소드명 : detectMime
     * 하는 일  : 확장자에 맞는 파일 서명인지 확인하고 서버가 정한 MIME 문자열을 돌려준다. (브라우저 값은 신뢰하지 않는다)
     * @param name  파일명(확장자 판단용)
     * @param bytes 파일 내용
     * @return MIME 문자열
     * @throws BusinessException 확장자와 실제 내용이 맞지 않을 때 (UNSUPPORTED_MEDIA_TYPE)
     */
    public String detectMime(String name, byte[] bytes) {
        String ext = SecureFileUtils.getExtension(name);
        if (!hasValidSignature(ext, bytes)) {
            throw new BusinessException(CommonErrorCode.UNSUPPORTED_MEDIA_TYPE);
        }
        return switch (ext) {
            case "pdf" -> "application/pdf";
            case "png" -> "image/png";
            case "jpg" -> "image/jpeg";
            case "txt" -> "text/plain";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            default -> "application/x-hwp";
        };
    }

    /** 확장자별 서명 검사. 허용 목록에 없는 확장자는 항상 false. */
    private boolean hasValidSignature(String ext, byte[] bytes) {
        return switch (ext) {
            case "pdf" -> startsWith(bytes, "%PDF-".getBytes(StandardCharsets.US_ASCII));
            case "png" -> startsWith(bytes, PNG_SIGNATURE);
            case "jpg" -> startsWith(bytes, JPG_SIGNATURE);
            case "docx", "xlsx", "pptx" -> isOfficeZip(bytes, ext);
            case "hwp" -> startsWith(bytes, HWP_SIGNATURE) && containsHwpMarker(bytes);
            case "txt" -> isPlainUtf8(bytes);
            default -> false;
        };
    }

    private boolean startsWith(byte[] bytes, byte[] prefix) {
        return bytes.length >= prefix.length && Arrays.equals(Arrays.copyOf(bytes, prefix.length), prefix);
    }

    private boolean containsHwpMarker(byte[] bytes) {
        String head = new String(bytes, 0, Math.min(bytes.length, HWP_SCAN_BYTES), StandardCharsets.ISO_8859_1);
        return head.contains("HWP Document File");
    }

    /** UTF-8 로 해석되고 탭·줄바꿈 외의 제어문자가 없으면 텍스트 파일로 본다. */
    private boolean isPlainUtf8(byte[] bytes) {
        try {
            String value = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
            return value.codePoints().noneMatch(c -> Character.isISOControl(c) && c != 9 && c != 10 && c != 13);
        } catch (CharacterCodingException ex) {
            return false;
        }
    }

    /** 최신 Office 파일은 ZIP 이다. 필수 파일 존재·경로 조작·매크로·압축 폭탄 여부를 확인한다. */
    private boolean isOfficeZip(byte[] bytes, String ext) {
        String requiredEntry = switch (ext) {
            case "docx" -> "word/document.xml";
            case "xlsx" -> "xl/workbook.xml";
            default -> "ppt/presentation.xml";
        };
        boolean hasDocument = false;
        boolean hasContentTypes = false;
        long totalBytes = 0;
        int entryCount = 0;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            byte[] buffer = new byte[8192];
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (++entryCount > MAX_ZIP_ENTRIES || isUnsafeEntry(entry.getName())) {
                    return false;
                }
                hasDocument |= entry.getName().equals(requiredEntry);
                hasContentTypes |= entry.getName().equals("[Content_Types].xml");
                int read;
                while ((read = zip.read(buffer)) != -1) {
                    totalBytes += read;
                    if (totalBytes > MAX_ZIP_TOTAL_BYTES) {
                        return false; // [주의] 해제 크기를 직접 세어 압축 폭탄(작은 파일이 거대하게 풀림)을 막는다
                    }
                }
            }
            return hasDocument && hasContentTypes;
        } catch (IOException ex) {
            return false;
        }
    }

    /** 상위 경로(..)·절대 경로·역슬래시·VBA 매크로 파일이 들어 있으면 위험한 항목으로 본다. */
    private boolean isUnsafeEntry(String entryName) {
        return entryName.contains("..") || entryName.startsWith("/") || entryName.contains("\\")
                || entryName.endsWith("vbaProject.bin");
    }
}

/* ============================================================================
 * [코드 리뷰] 문서 업로드 검증 모듈. 데이터 흐름: Service → validateName → readContent → detectMime → (통과) 저장.
 * - 보안 관련: 파일 업로드 검증(확장자 화이트리스트·서명·압축 폭탄 방어) → SonarQube·ZAP 점검 대상. (동작은 분리 전과 동일)
 * - TODO:[개선안] 확장자·서명 규칙이 늘면 확장자별 검사기를 enum/전략 객체로 분리한다. 바이러스 검사 연동은 별도 승인 필요.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 매직 넘버(파일 서명): 파일 맨 앞 몇 바이트는 형식마다 정해져 있다(PDF 는 "%PDF-"). 확장자만 바꿔 속이는 파일을 걸러낸다.
 * 2) 압축 폭탄: 작은 ZIP 이 풀리면 수 GB 가 되는 공격. 항목 수와 해제 크기에 상한을 둔다.
 * ============================================================================
 */
