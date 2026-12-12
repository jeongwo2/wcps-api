package com.ruda.wcp.module.content.library.service;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.content.library.LibraryErrorCode;
import com.ruda.wcp.module.content.library.dto.request.LibraryFileSaveRequest;
import com.ruda.wcp.module.content.library.dto.request.LibraryFileSearchRequest;
import com.ruda.wcp.module.content.library.dto.response.LibraryFileResponse;
import com.ruda.wcp.module.content.library.mapper.LibraryMapper;
import com.ruda.wcp.module.content.library.model.LibraryFile;
import com.ruda.wcp.module.content.library.model.LibraryGroup;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.shared.auth.AdministratorChecker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.library.service.LibraryService
 * 프로그램 목적: 통합 자료실 파일 정보 조회·등록·수정·삭제
 *  - 업무 설명: 실제 파일 바이너리 업로드(multipart)는 이 서비스 범위가 아니다. 파일 메타 정보만 관리하며 삭제는 논리 삭제(del_yn)다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LibraryService {

    private static final String REF_TYPE = "LIBRARY";
    private static final long BYTES_PER_KB = 1024L;
    private static final int MAX_EXTENSION_LENGTH = 10;
    // [주의] 경로 구분자·".." 를 허용하면 저장 경로를 벗어난 위치를 가리킬 수 있다
    private static final Pattern UNSAFE_NAME = Pattern.compile("[\\\\/:*?\"<>|]");

    private final LibraryMapper libraryMapper;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getFiles
     * 하는 일  : 자료실 파일 목록을 검색·페이징 조회한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * @throws BusinessException COM_403
     * <pre>
     *  [사용처] LibraryController.getFiles
     * </pre>
     */
    public PageResponse<LibraryFileResponse> getFiles(LibraryFileSearchRequest condition) {
        administratorChecker.requireAdministrator();
        long totalCount = libraryMapper.countFileList(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<LibraryFileResponse> content = libraryMapper.selectFileList(condition).stream()
                .map(LibraryFileResponse::from).toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /**
     * 메소드명 : createFile
     * 하는 일  : 자료실 파일 정보 등록. 파일명·확장자를 검증하고 분류 그룹을 찾거나 만든 뒤 파일 행을 저장한다
     * @throws BusinessException 파일명 규칙 위반(LIB_003), 허용되지 않은 확장자(LIB_002)
     */
    @Transactional
    public LibraryFileResponse createFile(LibraryFileSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        String extension = validatedExtension(request.getName());
        LibraryFile file = new LibraryFile();
        file.setFileGrpId(findOrCreateGroup(request.getCategory(), loginId));
        file.setOrgnlFileNm(request.getName());
        // 저장 파일명은 서버가 UUID 로 만든다 (원본 이름을 경로에 쓰지 않는다)
        file.setSrvrFileNm(UUID.randomUUID() + "." + extension);
        file.setStorageKey("library/" + file.getSrvrFileNm());
        file.setFileSzCnt(request.getSizeKb() * BYTES_PER_KB);
        file.setFileExtn(extension);
        file.markCreatedBy(loginId);
        libraryMapper.insertFile(file);
        return findSummary(file.getFileId());
    }

    /**
     * 메소드명 : updateFile
     * 하는 일  : 자료실 파일 정보(이름·분류·크기)를 수정한다. 확장자는 이름에서 다시 검증하고 분류가 없으면 새로 만든다.
     * @param fileId 파일 PK
     * @param request 파일 수정 요청
     * @return 수정된 파일 요약
     * @throws BusinessException FILE_NOT_FOUND, 확장자 오류, COM_403
     * <pre>
     *  [사용처] LibraryController.updateFile
     * </pre>
     */
    @Transactional
    public LibraryFileResponse updateFile(Long fileId, LibraryFileSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        findSummary(fileId);
        String extension = validatedExtension(request.getName());
        LibraryFile file = new LibraryFile();
        file.setFileId(fileId);
        file.setFileGrpId(findOrCreateGroup(request.getCategory(), loginId));
        file.setOrgnlFileNm(request.getName());
        file.setFileSzCnt(request.getSizeKb() * BYTES_PER_KB);
        file.setFileExtn(extension);
        file.markUpdatedBy(loginId);
        libraryMapper.updateFile(file);
        log.info("[자료실] 파일 수정 완료: fileId={}", fileId);
        return findSummary(fileId);
    }

    /**
     * 메소드명 : deleteFile
     * 하는 일  : 자료실 파일을 삭제한다. 삭제된 행이 없으면 대상이 없는 것으로 본다.
     * @param fileId 파일 PK
     * @throws BusinessException FILE_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] LibraryController.deleteFile
     * </pre>
     */
    @Transactional
    public void deleteFile(Long fileId) {
        String loginId = administratorChecker.requireAdministrator();
        if (libraryMapper.deleteFile(fileId, loginId) == 0) {
            throw new BusinessException(LibraryErrorCode.FILE_NOT_FOUND);
        }
        log.info("[자료실] 파일 삭제 완료: fileId={}", fileId);
    }

    /** 파일명 안전성과 확장자(파일 정책의 허용 목록)를 검사하고 소문자 확장자를 돌려준다 */
    private String validatedExtension(String name) {
        int dot = name.lastIndexOf('.');
        boolean invalid = UNSAFE_NAME.matcher(name).find() || name.contains("..") || dot <= 0 || dot == name.length() - 1;
        if (invalid) {
            throw new BusinessException(LibraryErrorCode.INVALID_FILE_NAME);
        }
        String extension = name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (extension.length() > MAX_EXTENSION_LENGTH) {
            throw new BusinessException(LibraryErrorCode.INVALID_FILE_NAME);
        }
        if (libraryMapper.countAllowedExtension(extension) == 0) {
            throw new BusinessException(LibraryErrorCode.EXTENSION_NOT_ALLOWED);
        }
        return extension;
    }

    /** 분류별 파일 그룹(LIBRARY + 분류명)을 찾고 없으면 만든다 */
    private Long findOrCreateGroup(String category, String loginId) {
        Long groupId = libraryMapper.selectGroupId(category);
        if (groupId != null) {
            return groupId;
        }
        LibraryGroup group = new LibraryGroup();
        group.setRefType(REF_TYPE);
        group.setRefId(category);
        group.markCreatedBy(loginId);
        libraryMapper.insertGroup(group);
        return group.getFileGrpId();
    }

    /**
     * 메소드명 : findSummary
     * 하는 일  : 파일 요약을 조회해 응답으로 변환한다.
     * @param fileId 파일 PK
     * @return 파일 요약
     * @throws BusinessException FILE_NOT_FOUND
     * <pre>
     *  [사용처] update 후 응답 조립
     * </pre>
     */
    private LibraryFileResponse findSummary(Long fileId) {
        CamelHashMap row = libraryMapper.selectFileSummary(fileId);
        if (row == null) {
            throw new BusinessException(LibraryErrorCode.FILE_NOT_FOUND);
        }
        return LibraryFileResponse.from(row);
    }
}

/* ============================================================================
 * [코드 리뷰] 통합 자료실 파일 정보 서비스. 데이터 흐름: 관리자 확인 → 파일명·확장자 검증(파일 정책 허용 목록) → 분류 그룹 확인·생성 → 메타 저장.
 * - 실제 파일 업로드는 이 서비스 범위가 아니다(메타만 관리). 저장 파일명은 서버가 UUID 로 만든다. 삭제는 논리 삭제.
 * - 보안 관련: 파일명 경로 문자·.. 차단, 허용 확장자 검증 → SonarQube·ZAP 점검 대상.
 *
 * [초보자 핵심 개념 2가지]
 * 1) UUID 저장명: 원본 파일명을 저장 경로에 쓰지 않아 경로 조작과 이름 충돌을 막는다.
 * 2) 논리 삭제: 행을 지우지 않고 del_yn 으로 표시해 이력과 참조를 보존한다.
 * ============================================================================
 */
