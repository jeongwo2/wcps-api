package com.ruda.wcp.global.util;

import java.nio.file.Path;
import java.time.LocalDate;

import org.apache.commons.lang3.StringUtils;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.UploadPathUtils
 * 프로그램 목적: 업로드 루트 설정값을 실제 절대경로로 바꾸고, DB 에는 루트 기준 상대경로("/" 구분자)만 저장하게 해서
 *               서버·폴더 위치가 바뀌어도 DB 를 고치지 않게 한다.
 *  - 업무 설명: 업로드 루트 = 파일 저장 최상위 폴더(웹 루트 밖). DB 저장 경로 예) 2026/11/3f2a...uuid.pdf
 *               읽을 때: 업로드 루트 + DB 상대경로 → 실제 파일 경로 (루트 밖으로 나가는 경로는 차단)
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 업로드 루트 해석(resolveUploadRoot)  2) 신규 저장 경로 생성(newStoredPath)
 *             3) 실제 경로 ↔ DB 상대경로 변환(toStoredPath / toRealPath)
 * 코딩 순서 : ① 설정값 → 절대경로 정규화 → ② 날짜 폴더 + UUID 저장명 생성 → ③ 루트 아래 여부 검증 후 변환
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성 (ACRS UploadPathUtil 참조 - 경로 검증은 SecureFileUtils 재사용, 저장 경로 생성 추가)
 * ============================================================================
 */
public final class UploadPathUtils {

    private static final char SEPARATOR = '/';
    private static final String MONTH_FORMAT = "%02d";

    private UploadPathUtils() {
    }

    /**
     * 메소드명 : resolveUploadRoot
     * 하는 일  : 설정된 업로드 루트를 절대경로로 바꾼다. 상대경로는 baseDir 기준으로 해석한다.
     * @param configuredDir 업로드 루트 설정값 (절대경로 또는 상대경로, 예: ../nas/uploads)
     * @param baseDir       상대경로 기준 폴더 (null·공백이면 실행 위치 user.dir 기준)
     * @return 정규화된(../ 제거) 업로드 루트 절대경로
     * @throws IllegalArgumentException 설정값이 비어 있을 때
     * <pre>
     *  [사용처] 파일 저장소 설정 Bean 초기화 (기동 시 1회)
     * </pre>
     */
    // [주의] 상대경로는 실행 위치(IDE·mvn·jar)마다 기준이 달라 저장 폴더가 바뀔 수 있다 → 운영은 절대경로 설정을 권장한다
    public static Path resolveUploadRoot(String configuredDir, String baseDir) {
        if (StringUtils.isBlank(configuredDir)) {
            throw new IllegalArgumentException("업로드 루트 설정값이 비어 있습니다.");
        }
        Path configured = Path.of(configuredDir.trim());
        if (configured.isAbsolute() || StringUtils.isBlank(baseDir)) {
            return configured.toAbsolutePath().normalize();
        }
        return Path.of(baseDir.trim()).resolve(configured).toAbsolutePath().normalize();
    }

    /**
     * 메소드명 : newStoredPath
     * 하는 일  : 신규 업로드 파일의 DB 저장 상대경로를 만든다 (yyyy/MM/UUID.확장자)
     * @param originalFileName 사용자가 올린 원본 파일명 (확장자만 사용, 화이트리스트 검사는 호출 전에 완료)
     * @param date             저장 기준일 (보통 DateTimeUtils.today())
     * @return 예: 2026/11/3f2a…-….pdf
     */
    public static String newStoredPath(String originalFileName, LocalDate date) {
        // 날짜별 폴더: 한 폴더에 파일이 수십만 개 쌓여 느려지는 것을 막고, 보관 기간별 정리를 쉽게 한다
        // 저장명은 UUID: 원본 파일명을 쓰면 덮어쓰기·경로 조작·웹셸 실행 위험이 있다
        return date.getYear() + String.valueOf(SEPARATOR) + String.format(MONTH_FORMAT, date.getMonthValue())
                + SEPARATOR + SecureFileUtils.createStoredFileName(originalFileName);
    }

    /**
     * 메소드명 : toStoredPath
     * 하는 일  : 업로드 루트 아래 파일의 절대경로를 DB 저장용 상대경로("/" 구분자)로 바꾼다
     * @param uploadRoot 업로드 루트 절대경로
     * @param file       업로드 루트 아래 파일 경로
     * @return 예: 2026/11/a1b2.pdf (Windows 에서도 "/" 로 통일)
     * @throws IllegalArgumentException 인자가 없거나, 파일이 루트 밖이거나 루트 자체일 때
     */
    public static String toStoredPath(Path uploadRoot, Path file) {
        if (uploadRoot == null || file == null) {
            throw new IllegalArgumentException("업로드 루트와 파일 경로는 필수입니다.");
        }
        Path root = uploadRoot.toAbsolutePath().normalize();
        Path target = file.toAbsolutePath().normalize();
        // startsWith 는 문자열이 아닌 경로 단위 비교라 /upload 와 /upload2 를 구분한다
        if (!target.startsWith(root) || target.equals(root)) {
            throw new IllegalArgumentException("파일이 업로드 루트 아래에 있지 않습니다.");
        }
        return root.relativize(target).toString().replace('\\', SEPARATOR);
    }

    /**
     * 메소드명 : toRealPath
     * 하는 일  : DB 저장 상대경로를 실제 파일 경로로 바꾼다 (../ 등으로 루트를 벗어나면 거부)
     * @param uploadRoot 업로드 루트 절대경로
     * @param storedPath DB 에 저장된 상대경로
     * @return 실제 파일 경로
     * @throws IllegalArgumentException 경로가 비었거나 루트 밖을 가리킬 때
     * <pre>
     *  [사용처] 파일 다운로드·미리보기 (파일 ID 로 DB 조회 → storedPath → 이 메서드)
     * </pre>
     */
    public static Path toRealPath(Path uploadRoot, String storedPath) {
        // 경로 조작 차단 로직은 SecureFileUtils 한 곳에만 둔다 (중복 구현 방지)
        return SecureFileUtils.resolveUnder(uploadRoot, storedPath);
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 업로드 경로 규칙 단일화. 데이터 흐름:
 *   저장) 원본명 → newStoredPath → toRealPath(루트, 상대경로) 로 실제 위치 계산 → 파일 쓰기 → 상대경로만 DB 저장
 *   조회) 파일 ID → DB 상대경로 → toRealPath → 파일 읽기
 * - 개선 포인트(ACRS 원본 대비) : 프로젝트 전용 시스템 프로퍼티(app.project-root) 의존 제거(기준 폴더를 인자로 받음),
 *   루트 자체를 파일로 저장하는 경우 거부, 상대경로 → 실제 경로 변환을 SecureFileUtils 로 통일, 날짜 폴더 저장 경로 생성 추가.
 * - TODO:[개선안] 업로드 루트 설정 키(예: wcp.file.upload-dir)와 저장소 Bean 은 파일 모듈(platform/file) 구현 시 정한다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 절대경로 vs 상대경로 : 상대경로는 "지금 실행 중인 위치"에 따라 가리키는 곳이 달라진다. 그래서 기동 시 한 번 절대경로로 바꿔 둔다.
 * 2) normalize / startsWith : normalize 는 a/../b 를 b 로 정리한다. 정리한 뒤 루트 아래인지 확인해야 ../../etc/passwd 같은 경로 조작을 막을 수 있다.
 * ============================================================================
 */
