package com.ruda.wcp.module.devportal.doc.service;

import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.devportal.DevPortalErrorCode;
import com.ruda.wcp.module.devportal.doc.dto.DevDocResponse;
import com.ruda.wcp.module.devportal.doc.dto.DevDocSaveRequest;
import com.ruda.wcp.module.devportal.doc.dto.DevDocSearchRequest;
import com.ruda.wcp.module.devportal.doc.mapper.DevDocMapper;
import com.ruda.wcp.module.devportal.support.service.DeveloperChecker;
import com.ruda.wcp.global.security.AdministratorChecker;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.devportal.doc.service.DevDocService
 * 프로그램 목적: 개발 문서 카탈로그 — 기능·화면 명세(DVP_FUNC_DOC), 인터페이스 명세(DVP_IF_DOC), 공통 UI·모듈 예제(DVP_UI_KIT),
 *               개발환경·표준 가이드(DVP_GUIDE)를 조회하고 관리자가 등록·수정·삭제한다.
 *  - 업무 설명: 저장소(docs) 파일을 읽지 않고 등록된 문서만 보여 준다. 문서마다 관련 화면·API·테이블·소스 위치를 연결해 두어
 *               유지보수 개발자가 기능 ID 나 화면 ID 로 검색해 관련 자료를 한 번에 찾을 수 있다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 문서 목록(유형·검색)·상세  2) 등록·수정·논리 삭제(최고관리자)
 * 코딩 순서 : ① 권한 확인 → ② 중복(유형+코드) 검증 → ③ 저장 → ④ 응답 변환
 *  - 책임      : 개발 문서 업무 규칙 (SQL 은 DevDocMapper)
 *  - 허용 의존 : global, module.devportal 내부
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class DevDocService {

    /** 관련 테이블 최대 개수 */
    private static final int MAX_TABLES = 30;
    /** 테이블 물리명 허용 형식(영문·숫자·밑줄·점, 64자 이하) */
    private static final java.util.regex.Pattern TABLE_NAME = java.util.regex.Pattern.compile("^[A-Za-z0-9_.]{1,64}$");

    private final DevDocMapper mapper;
    private final DeveloperChecker developerChecker;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getDocs
     * 하는 일  : 개발 문서 목록(본문 제외)을 유형·검색어로 조회한다.
     * <pre>[사용처] DevDocController.getDocs</pre>
     */
    public PageResponse<DevDocResponse> getDocs(DevDocSearchRequest condition) {
        String loginId = developerChecker.requireDeveloper();
        var menus = developerChecker.availableMenus(loginId);
        if (condition.getType() != null && !menus.contains(menuOf(condition.getType()))) {
            throw new BusinessException(com.ruda.wcp.global.exception.CommonErrorCode.FORBIDDEN);
        }
        var types = List.of("FUNC", "IF", "UI_KIT", "GUIDE").stream().filter(type -> menus.contains(menuOf(type))).toList();
        if (types.isEmpty()) {
            throw new BusinessException(com.ruda.wcp.global.exception.CommonErrorCode.FORBIDDEN);
        }
        condition.restrictTo(types);
        long total = mapper.count(condition);
        if (total == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<DevDocResponse> rows = mapper.selectList(condition).stream().map(row -> DevDocResponse.from(row, false)).toList();
        return PageResponse.of(rows, total, condition);
    }

    /**
     * 메소드명 : getDoc
     * 하는 일  : 문서 상세(본문 포함)를 반환한다.
     * @throws BusinessException DVP_009 문서 없음
     * <pre>[사용처] DevDocController.getDoc</pre>
     */
    public DevDocResponse getGuide(Long docId, boolean forEdit) {
        if (forEdit) {
            administratorChecker.requireAdministrator();
        }
        return getTypedDocument(docId, "GUIDE");
    }

    public DevDocResponse getTypedDocument(Long docId, String type) {
        developerChecker.requireDeveloper(menuOf(type));
        CamelHashMap row = findOrThrow(docId);
        if (!type.equals(row.getString("docTypeCode"))) {
            throw new BusinessException(DevPortalErrorCode.DOC_NOT_FOUND);
        }
        return DevDocResponse.from(row, true);
    }

    public DevDocResponse getDoc(Long docId) {
        String loginId = developerChecker.requireDeveloper();
        CamelHashMap row = findOrThrow(docId);
        developerChecker.requireMenu(loginId, menuOf(row.getString("docTypeCode")));
        return DevDocResponse.from(row, true);
    }

    /**
     * 메소드명 : createDoc
     * 하는 일  : 문서를 등록한다. 같은 유형에 같은 코드가 있으면 거부한다. 최고관리자만 가능하다.
     * @throws BusinessException DVP_010 코드 중복, COM_403 권한 없음
     * <pre>[사용처] DevDocController.createDoc</pre>
     */
    @Transactional
    public DevDocResponse createDoc(DevDocSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        developerChecker.requireMenu(loginId, menuOf(request.type()));
        if (mapper.countByCode(request.type(), request.code(), 0L) > 0) {
            throw new BusinessException(DevPortalErrorCode.DOC_DUPLICATED);
        }
        CamelHashMap values = values(request, loginId).set("docTypeCode", request.type()).set("docCode", request.code());
        try {
            mapper.insert(values);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(DevPortalErrorCode.DOC_DUPLICATED); // 동시 등록이 UNIQUE 제약에서 걸린 경우
        }
        replaceTables(values.getLong("docId"), request.tableNames(), loginId);
        return DevDocResponse.from(findOrThrow(values.getLong("docId")), true);
    }

    /**
     * 메소드명 : updateDoc
     * 하는 일  : 문서 내용을 수정한다(유형·코드는 바꾸지 않는다). 최고관리자만 가능하다.
     * @throws BusinessException DVP_009 문서 없음, COM_403 권한 없음
     * <pre>[사용처] DevDocController.updateDoc</pre>
     */
    @Transactional
    public DevDocResponse updateDoc(Long docId, DevDocSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        CamelHashMap current = findOrThrow(docId);
        developerChecker.requireMenu(loginId, menuOf(current.getString("docTypeCode")));
        CamelHashMap values = values(request, loginId).set("docId", docId);
        if (mapper.update(values) == 0) {
            throw new BusinessException(DevPortalErrorCode.DOC_NOT_FOUND);
        }
        replaceTables(docId, request.tableNames(), loginId);
        return DevDocResponse.from(findOrThrow(docId), true);
    }

    /**
     * 메소드명 : deleteDoc
     * 하는 일  : 문서를 논리 삭제(use_yn = N)한다. 최고관리자만 가능하다.
     * @throws BusinessException DVP_009 문서 없음, COM_403 권한 없음
     * <pre>[사용처] DevDocController.deleteDoc</pre>
     */
    @Transactional
    public void deleteDoc(Long docId) {
        String loginId = administratorChecker.requireAdministrator();
        developerChecker.requireMenu(loginId, menuOf(findOrThrow(docId).getString("docTypeCode")));
        if (mapper.disable(docId, loginId) == 0) {
            throw new BusinessException(DevPortalErrorCode.DOC_NOT_FOUND);
        }
    }

    // ------------------------------------------------------------------------
    // [내부] 조회 · 값 구성
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : findOrThrow
     * 하는 일  : 개발 문서 1건을 조회하고 없으면 예외를 던진다.
     * @param docId 문서 PK
     * @return 문서 행
     * @throws BusinessException DOC_NOT_FOUND
     * <pre>
     *  [사용처] 문서 수정·삭제
     * </pre>
     */
    private String menuOf(String type) {
        return switch (type) {
            case "FUNC" -> "DVP_FUNC_DOC";
            case "IF" -> "DVP_IF_DOC";
            case "UI_KIT" -> "DVP_UI_KIT";
            default -> "DVP_GUIDE";
        };
    }

    private CamelHashMap findOrThrow(Long docId) {
        CamelHashMap row = mapper.selectOne(docId);
        if (row == null) {
            throw new BusinessException(DevPortalErrorCode.DOC_NOT_FOUND);
        }
        return row;
    }

    /**
     * 메소드명 : replaceTables
     * 하는 일  : 화면에서 쉼표로 받은 관련 테이블 목록을 정규화된 자식 테이블(tb_dev_doc_table)에 다시 저장한다.
     *            공백 제거·중복 제거·빈 값 무시 후 최대 30개, 각 이름은 영문·숫자·밑줄·점만 허용한다(길이 64 이하).
     * @param docId       문서 PK
     * @param tableNames  쉼표로 구분한 테이블 목록(없으면 모두 삭제)
     * @param loginId     수행자 로그인 ID
     * @throws BusinessException COM_400 형식 오류·개수 초과
     */
    private void replaceTables(Long docId, String tableNames, String loginId) {
        List<String> tables = java.util.Arrays.stream(StringUtils.defaultString(tableNames).split(","))
                .map(String::trim).filter(name -> !name.isEmpty()).distinct().toList();
        if (tables.size() > MAX_TABLES || tables.stream().anyMatch(name -> !TABLE_NAME.matcher(name).matches())) {
            throw new BusinessException(com.ruda.wcp.global.exception.CommonErrorCode.INVALID_INPUT);
        }
        mapper.deleteTables(docId);
        if (!tables.isEmpty()) {
            mapper.insertTables(docId, tables, loginId);
        }
    }

    /** 등록·수정 공통 값. 빈 문자열은 null 로 저장하고 정렬 순서 기본값은 0 이다. */
    private CamelHashMap values(DevDocSaveRequest request, String loginId) {
        return new CamelHashMap()
                .set("title", request.title().trim())
                .set("summary", StringUtils.trimToNull(request.summary()))
                .set("content", StringUtils.trimToNull(request.content()))
                .set("screenCode", StringUtils.trimToNull(request.screenCode()))
                .set("apiPath", StringUtils.trimToNull(request.apiPath()))
                .set("sourcePath", StringUtils.trimToNull(request.sourcePath()))
                .set("sortOrdr", request.sortOrder() == null ? 0 : request.sortOrder())
                .set("loginId", loginId);
    }
}

/* ============================================================================
 * [코드 리뷰] 개발 문서 서비스. 데이터 흐름: Controller → 권한 → (조회) 건수·목록·DTO / (변경) 중복 검증 → 저장 → 응답.
 * - 보안 관련: 서버 인가(조회=개발자, 변경=최고관리자), 본문은 일반 텍스트로만 저장·표시(XSS 방어는 화면 textContent) → SonarQube·ZAP 점검 대상.
 * - TODO:[개선안] 문서가 많아지면 첨부(다이어그램·ERD 이미지)와 버전 이력이 필요하다. 파일 업로드는 SecureFileUtils 규칙을 따른다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 논리 삭제: 행을 지우지 않고 use_yn 만 바꿔 이력과 참조를 보존한다. 같은 코드로 다시 등록하려면 기존 행을 되살리는 별도 기능이 필요하다.
 * 2) 목록과 상세 분리: 본문이 큰 문서는 목록에서 제외하고 상세에서만 내려 주어 응답 크기를 줄인다.
 * ============================================================================
 */
