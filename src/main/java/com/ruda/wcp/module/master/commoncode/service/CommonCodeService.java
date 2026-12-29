package com.ruda.wcp.module.master.commoncode.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.excel.ExcelUtils;
import com.ruda.wcp.global.excel.ExcelUtils.ExcelColumn;
import com.ruda.wcp.module.master.commoncode.CommonCodeErrorCode;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.module.master.commoncode.dto.request.CodeBulkRequest;
import com.ruda.wcp.module.master.commoncode.dto.request.CodeSaveRequest;
import com.ruda.wcp.module.master.commoncode.dto.request.CodeBatchSaveRequest;
import com.ruda.wcp.module.master.commoncode.dto.response.CodeResponse;
import com.ruda.wcp.module.master.commoncode.model.Code;
import com.ruda.wcp.module.master.commoncode.dto.request.CodeGroupCreateRequest;
import com.ruda.wcp.module.master.commoncode.dto.request.CodeGroupSearchRequest;
import com.ruda.wcp.module.master.commoncode.dto.request.CodeGroupUpdateRequest;
import com.ruda.wcp.module.master.commoncode.dto.response.CodeGroupDetailResponse;
import com.ruda.wcp.module.master.commoncode.dto.response.CodeGroupResponse;
import com.ruda.wcp.module.master.commoncode.mapper.CommonCodeMapper;
import com.ruda.wcp.module.master.commoncode.model.CodeGroup;
import com.ruda.wcp.global.security.CurrentUserProvider;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.code.CodeProvider;
import com.ruda.wcp.global.audit.HistoryRecorder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.commoncode.service.CommonCodeService
 * 프로그램 목적: 화면·업무에서 함께 쓰는 공통코드(코드그룹)를 조회·등록·수정·삭제하고, 사용 중인 코드가 깨지지 않도록 업무 규칙을 지킨다.
 *  - 업무 설명: 공통코드 = 사용여부(Y/N), 사용자 상태(01/02/03)처럼 여러 화면이 공유하는 선택값 목록.
 *               코드그룹(USE_YN) 아래에 상세 코드(Y, N)가 달린다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 코드그룹 목록 페이징 조회  2) 코드그룹 등록(코드 중복 방지)  3) 코드그룹 삭제(하위 코드가 있으면 거부)
 * 코딩 순서 : ① Mapper·XML(SQL) 작성 → ② ErrorCode(CMC_xxx) 정의 → ③ Service 업무 규칙·트랜잭션 → ④ Controller 연결 → ⑤ 테스트
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 로직 Bean 으로 등록 (Controller 가 생성자 주입으로 받아 사용)
@Slf4j
@RequiredArgsConstructor // final 필드를 받는 생성자 자동 생성 → 생성자 주입(DI)
@Transactional(readOnly = true) // 기본은 읽기 전용 트랜잭션: 조회 성능 향상, 실수로 인한 변경 방지
public class CommonCodeService {

    /*
     * DI(의존성 주입): new 로 직접 만들지 않고 Spring 이 만들어 둔 객체(Bean)를 생성자로 받는다.
     * final + 생성자 주입이면 누락 시 기동 단계에서 바로 오류가 나서 안전하다.
     */
    private final CommonCodeMapper commonCodeMapper;
    private final CurrentUserProvider currentUserProvider;
    private final AdministratorChecker administratorChecker;
    private final CodeProvider codeProvider; // 공통코드 캐시: 변경이 커밋되면 다시 읽도록 요청
    private final HistoryRecorder historyRecorder; // 기준정보 변경 이력 (같은 트랜잭션에서 기록)

    /**
     * 메소드명 : getCodeGroups
     * 하는 일  : [2 단계] 검색 조건(키워드·사용여부·정렬)으로 코드그룹 목록을 페이지 단위로 조회한다.
     * @param condition 검색어·사용여부·정렬·페이지 번호·크기가 담긴 검색 DTO
     * @return 현재 페이지 목록 + 전체 건수 (조회 결과가 없으면 빈 목록, 0건)
     * <pre>
     *  [사용처] CommonCodeController.getCodeGroups (GET /api/master/code-groups)
     * </pre>
     */
    public PageResponse<CodeGroupResponse> getCodeGroups(CodeGroupSearchRequest condition) {
        // 건수를 먼저 조회: 0건이면 목록 SQL 을 생략해 DB 부하를 줄인다
        long totalCount = commonCodeMapper.countCodeGroupList(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        /*
         * Stream: 목록을 하나씩 꺼내 변환하는 문법. map(CodeGroupResponse::from) = 각 DB 모델을 응답 DTO 로 바꾼다.
         * 메서드 참조(::)는 람다 (g -> CodeGroupResponse.from(g)) 의 줄임 표현이다.
         * DB 모델을 그대로 내보내지 않는 이유: 내부 컬럼이 화면에 노출되는 것을 막기 위해서다.
         */
        List<CodeGroupResponse> content = commonCodeMapper.selectCodeGroupList(condition).stream()
                .map(CodeGroupResponse::from)
                .toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /**
     * 메소드명 : getCodeGroup
     * 하는 일  : [2 단계] 코드그룹 1건과 하위 상세 코드 목록을 함께 조회한다.
     * @param codeGrpId 코드그룹 PK
     * @return 코드그룹 상세 + 상세 코드 목록
     * @throws BusinessException CMC_001 (404) 코드그룹이 없을 때
     * <pre>
     *  [사용처] CommonCodeController.getCodeGroup (GET /api/master/code-groups/{codeGrpId})
     * </pre>
     */
    public CodeGroupDetailResponse getCodeGroup(Long codeGrpId) {
        CodeGroup codeGroup = findCodeGroup(codeGrpId);
        return CodeGroupDetailResponse.of(codeGroup, commonCodeMapper.selectCodeList(codeGrpId));
    }

    public List<CodeResponse> getAdminCodes(Long groupId) {
        administratorChecker.requireAdministrator();
        return getCodeGroup(groupId).codes();
    }

    public CodeResponse getAdminCode(Long groupId, Long codeId) {
        administratorChecker.requireAdministrator();
        return commonCodeMapper.selectCode(groupId, codeId).map(CodeResponse::from)
                .orElseThrow(() -> new BusinessException(CommonCodeErrorCode.CODE_NOT_FOUND));
    }

    public ExportFile exportCodes(Long groupId) {
        List<CodeResponse> rows = getAdminCodes(groupId);
        if (rows.size() > 10_000) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        return ExcelUtils.toExportFile("common-codes.xlsx", "공통코드", List.of(
                new ExcelColumn<>("코드", CodeResponse::codeVal),
                new ExcelColumn<>("코드명", CodeResponse::codeNm),
                new ExcelColumn<>("사용 여부", CodeResponse::useYn)), rows);
    }

    public void refreshCache() {
        administratorChecker.requireAdministrator();
        codeProvider.refresh();
    }

    /** 신규 상세코드 입력 시 같은 그룹의 코드값 중복을 확인한다. */
    public boolean isCodeDuplicated(Long codeGrpId, String codeVal) {
        findCodeGroup(codeGrpId);
        return commonCodeMapper.countCodeByValue(codeGrpId, codeVal, null) > 0;
    }

    /**
     * 메소드명 : createCodeGroup
     * 하는 일  : [3 단계] 코드그룹을 등록한다. 같은 코드그룹 코드가 있으면 등록하지 않는다.
     * @param request 등록 요청 DTO (코드그룹 코드·명·설명·사용여부, 서버에서 검증 완료)
     * @return 등록된 코드그룹 (DB 가 발급한 PK, 감사 컬럼 포함)
     * @throws BusinessException CMC_002 (409) 코드그룹 코드 중복
     * <pre>
     *  [사용처] CommonCodeController.createCodeGroup (POST /api/master/code-groups)
     * </pre>
     */
    @Transactional // 쓰기 트랜잭션: 메서드 안의 DB 작업이 모두 성공해야 반영(commit), 예외 시 전부 취소(rollback)
    public CodeGroupResponse createCodeGroup(CodeGroupCreateRequest request) {
        administratorChecker.requireAdministrator();
        codeProvider.refreshAfterCommit(); // 커밋 후 공통코드 캐시 갱신 예약
        // [1] 중복 검사: 업무 키(코드그룹 코드)가 같으면 화면에서 어떤 코드인지 구분할 수 없으므로 막는다
        // [주의] 두 사용자가 동시에 같은 코드를 등록하면 둘 다 검사를 통과할 수 있다
        //        → DB UNIQUE 제약이 최종 방어선이고, 이때는 GlobalExceptionHandler 가 409(COM_409)로 응답한다
        if (commonCodeMapper.countCodeGroupByCode(request.getCodeGrpCode()) > 0) {
            throw new BusinessException(CommonCodeErrorCode.CODE_GROUP_DUPLICATED);
        }

        // [2] 요청 DTO → DB 모델 변환 + 감사 컬럼(등록자) 설정
        //     등록자는 요청 본문이 아닌 로그인 정보에서 가져온다 (값 위조 방지)
        CodeGroup codeGroup = request.toModel();
        codeGroup.markCreatedBy(currentUserProvider.getLoginId());

        // [3] 저장: useGeneratedKeys 설정으로 INSERT 후 발급된 PK 가 codeGroup.codeGrpId 에 채워진다
        commonCodeMapper.insertCodeGroup(codeGroup);
        log.info("[공통코드] 그룹 등록 완료: codeGrpId={}", codeGroup.getCodeGrpId());

        // [4] 재조회 후 응답: created_at 등 DB 기본값으로 채워진 컬럼까지 정확히 돌려주기 위해서다
        return CodeGroupResponse.from(findCodeGroup(codeGroup.getCodeGrpId()));
    }

    /**
     * 메소드명 : updateCodeGroup
     * 하는 일  : [2 단계] 코드그룹 명·설명·사용여부를 수정한다. 코드그룹 코드(업무 키)는 바꾸지 않는다.
     * @param codeGrpId 수정할 코드그룹 PK (URL 경로 값)
     * @param request   수정 요청 DTO
     * @return 수정된 코드그룹
     * @throws BusinessException CMC_001 (404) 수정 대상이 없을 때
     * <pre>
     *  [사용처] CommonCodeController.updateCodeGroup (PUT /api/master/code-groups/{codeGrpId})
     * </pre>
     */
    @Transactional // 쓰기 트랜잭션
    public CodeGroupResponse updateCodeGroup(Long codeGrpId, CodeGroupUpdateRequest request) {
        administratorChecker.requireAdministrator();
        codeProvider.refreshAfterCommit(); // 커밋 후 공통코드 캐시 갱신 예약
        CodeGroup codeGroup = request.toModel(codeGrpId);
        codeGroup.markUpdatedBy(currentUserProvider.getLoginId());

        // 수정 건수 0 = 대상 없음: 조회 후 수정하는 대신 결과 건수로 판단해 SQL 1회를 줄인다
        if (commonCodeMapper.updateCodeGroup(codeGroup) == 0) {
            throw new BusinessException(CommonCodeErrorCode.CODE_GROUP_NOT_FOUND);
        }
        return CodeGroupResponse.from(findCodeGroup(codeGrpId));
    }

    /**
     * 메소드명 : deleteCodeGroup
     * 하는 일  : [3 단계] 코드그룹을 삭제한다. 하위 상세 코드가 남아 있으면 삭제하지 않는다.
     * @param codeGrpId 삭제할 코드그룹 PK
     * @throws BusinessException CMC_001 (404) 대상 없음, CMC_003 (409) 하위 코드가 있어 삭제 불가
     * <pre>
     *  [사용처] CommonCodeController.deleteCodeGroup (DELETE /api/master/code-groups/{codeGrpId})
     * </pre>
     */
    @Transactional // 쓰기 트랜잭션
    public void deleteCodeGroup(Long codeGrpId) {
        administratorChecker.requireAdministrator();
        codeProvider.refreshAfterCommit(); // 커밋 후 공통코드 캐시 갱신 예약
        // [1] 존재 확인: 없는 PK 를 지우려 하면 404 로 명확히 알려 준다
        findCodeGroup(codeGrpId);

        // [2] 사용 중 확인: 상세 코드가 있는 그룹을 지우면 그 코드를 쓰는 화면·데이터가 깨지므로 막는다
        // [주의] 검사 직후 다른 사용자가 상세 코드를 추가하면 FK 제약 위반이 발생 → 409(COM_409)로 응답된다
        if (commonCodeMapper.countCodeByGroup(codeGrpId) > 0) {
            throw new BusinessException(CommonCodeErrorCode.CODE_GROUP_IN_USE);
        }

        // [3] 삭제
        commonCodeMapper.deleteCodeGroup(codeGrpId);
        log.info("[공통코드] 그룹 삭제 완료: codeGrpId={}", codeGrpId);
    }

    /**
     * 메소드명 : findCodeGroup
     * 하는 일  : [1 단계] PK 로 코드그룹을 조회하고, 없으면 404 업무 예외를 던진다 (조회·수정·삭제 공통).
     * @param codeGrpId 코드그룹 PK
     * @return 코드그룹 DB 모델
     * @throws BusinessException CMC_001 (404)
     */
    /**
     * 메소드명 : createCode
     * 하는 일  : 상세 코드 등록. 같은 그룹 안에서 코드값 중복이면 거부
     * @param codeGrpId 소속 그룹 PK
     * @param request 등록 값
     * @return 등록된 상세 코드
     * @throws BusinessException 그룹 없음(CMC_001), 코드값 중복(CMC_005)
     */
    @Transactional
    public CodeResponse createCode(Long codeGrpId, CodeSaveRequest request) {
        administratorChecker.requireAdministrator();
        codeProvider.refreshAfterCommit(); // 커밋 후 공통코드 캐시 갱신 예약
        findCodeGroup(codeGrpId);
        requireValidPeriod(request);
        if (commonCodeMapper.countCodeByValue(codeGrpId, request.getCodeVal(), null) > 0) {
            throw new BusinessException(CommonCodeErrorCode.CODE_DUPLICATED);
        }
        Code code = request.toModel(codeGrpId, null);
        code.markCreatedBy(currentUserProvider.getLoginId());
        commonCodeMapper.insertCode(code);
        log.info("[공통코드] 코드 등록 완료: codeGrpId={}, cmmnCodeId={}", codeGrpId, code.getCmmnCodeId());
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_CODE, codeKey(codeGrpId, code.getCodeVal()), code.getCmmnCodeId(),
                HistoryRecorder.MASTER_CREATE, null, snapshot(code));
        return CodeResponse.from(findCode(codeGrpId, code.getCmmnCodeId()));
    }

    /** [3 단계] 셀 편집 결과를 한 번에 저장한다. 어느 행이든 실패하면 모든 코드와 이력을 되돌린다. */
    @Transactional
    public List<CodeResponse> saveCodes(Long codeGrpId, CodeBatchSaveRequest request) {
        administratorChecker.requireAdministrator();
        java.util.Set<Long> requestedIds = new java.util.HashSet<>();
        for (CodeBatchSaveRequest.Item item : request.items()) {
            if (item.codeId() != null && !requestedIds.add(item.codeId())) {
                throw new BusinessException(CommonErrorCode.INVALID_INPUT);
            }
        }
        // 여러 요청이 같은 코드를 편집해도 잠금 순서를 통일하고, 쓰기 전에 조회 버전을 모두 확인한다.
        request.items().stream().filter(item -> item.codeId() != null)
                .sorted(java.util.Comparator.comparing(CodeBatchSaveRequest.Item::codeId)).forEach(item -> {
                    Code current = commonCodeMapper.lockCode(codeGrpId, item.codeId())
                            .orElseThrow(() -> new BusinessException(CommonCodeErrorCode.CODE_NOT_FOUND));
                    if (item.version() == null || !item.version().equals(current.getUpdatedAt())) {
                        throw new BusinessException(CommonErrorCode.CONFLICT);
                    }
                });
        return request.items().stream()
                .map(item -> item.codeId() == null ? createCode(codeGrpId, item.value()) : updateCode(codeGrpId, item.codeId(), item.value()))
                .toList();
    }

    /**
     * 메소드명 : updateCode
     * 하는 일  : 상세 코드 수정. 코드값을 바꾸면 같은 그룹의 다른 코드와 중복되는지 확인
     * @param codeGrpId 소속 그룹 PK
     * @param cmmnCodeId 상세 코드 PK
     * @param request 수정 값
     * @return 수정된 상세 코드
     * @throws BusinessException 코드 없음(CMC_004), 코드값 중복(CMC_005)
     */
    @Transactional
    public CodeResponse updateCode(Long codeGrpId, Long cmmnCodeId, CodeSaveRequest request) {
        administratorChecker.requireAdministrator();
        codeProvider.refreshAfterCommit(); // 커밋 후 공통코드 캐시 갱신 예약
        Code before = findCode(codeGrpId, cmmnCodeId);
        if (!before.getCodeVal().equals(request.getCodeVal())) {
            throw new BusinessException(CommonCodeErrorCode.CODE_VALUE_IMMUTABLE);
        }
        requireValidPeriod(request);
        if (commonCodeMapper.countCodeByValue(codeGrpId, request.getCodeVal(), cmmnCodeId) > 0) {
            throw new BusinessException(CommonCodeErrorCode.CODE_DUPLICATED);
        }
        Code code = request.toModel(codeGrpId, cmmnCodeId);
        code.markUpdatedBy(currentUserProvider.getLoginId());
        commonCodeMapper.updateCode(code);
        log.info("[공통코드] 코드 수정 완료: codeGrpId={}, cmmnCodeId={}", codeGrpId, cmmnCodeId);
        // 값이 실제로 바뀐 경우만 이력을 남긴다 (복원 시 변경 전 값을 그대로 쓴다)
        if (!snapshot(before).equals(snapshot(code))) {
            historyRecorder.recordMasterChange(HistoryRecorder.TARGET_CODE, codeKey(codeGrpId, before.getCodeVal()), cmmnCodeId,
                    HistoryRecorder.MASTER_UPDATE, snapshot(before), snapshot(code));
        }
        return CodeResponse.from(findCode(codeGrpId, cmmnCodeId));
    }

    /**
     * 메소드명 : deleteCodes
     * 하는 일  : 저장된 상세 코드의 물리 삭제 요청을 거부한다.
     * @param codeGrpId 소속 그룹 PK
     * @param request 삭제할 코드 PK 목록
     * @throws BusinessException 물리 삭제 금지(CODE-E409-NO-DELETE)
     */
    @Transactional
    public void deleteCodes(Long codeGrpId, CodeBulkRequest request) {
        administratorChecker.requireAdministrator();
        throw new BusinessException(CommonCodeErrorCode.CODE_DELETE_FORBIDDEN);
    }

    /** 유효기간 종료일이 시작일보다 앞서면 거부한다 (둘 다 있을 때만 비교) */
    private void requireValidPeriod(CodeSaveRequest request) {
        if (request.getValidFrom() != null && request.getValidTo() != null && request.getValidTo().isBefore(request.getValidFrom())) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    /** 기준 키: 코드그룹 코드.코드값 (이력 화면 표시용) */
    private String codeKey(Long codeGrpId, String codeVal) {
        return findCodeGroup(codeGrpId).getCodeGrpCode() + "." + codeVal;
    }

    /** 복원에 필요한 항목만 JSON 으로 만든다 (코드값·코드명·정렬·사용여부) */
    private String snapshot(Code code) {
        java.util.Map<String, Object> map = new java.util.LinkedHashMap<>();
        map.put("codeVal", code.getCodeVal());
        map.put("codeNm", code.getCodeNm());
        map.put("sortOrdr", code.getSortOrdr());
        map.put("useYn", code.getUseYn());
        return com.ruda.wcp.global.util.JsonUtils.toJson(map);
    }

    /**
     * 메소드명 : saveCodeOrder
     * 하는 일  : 상세 코드 정렬 순서 일괄 저장
     * @param codeGrpId 소속 그룹 PK
     * @param request 코드 PK + 정렬 순서 목록
     * @throws BusinessException 정렬 순서 누락(COM_400), 코드 없음(CMC_004)
     */
    @Transactional
    public void saveCodeOrder(Long codeGrpId, CodeBulkRequest request) {
        administratorChecker.requireAdministrator();
        codeProvider.refreshAfterCommit(); // 커밋 후 공통코드 캐시 갱신 예약
        findCodeGroup(codeGrpId);
        String loginId = currentUserProvider.getLoginId();
        for (CodeBulkRequest.Item item : request.getItems()) {
            if (item.getSortOrdr() == null) {
                throw new BusinessException(CommonErrorCode.INVALID_INPUT);
            }
            if (commonCodeMapper.updateCodeSortOrder(codeGrpId, item.getCmmnCodeId(), item.getSortOrdr(), loginId) == 0) {
                throw new BusinessException(CommonCodeErrorCode.CODE_NOT_FOUND);
            }
        }
    }

    /**
     * 메소드명 : findCode
     * 하는 일  : 코드 1건을 조회하고 없으면 예외를 던진다.
     * @param codeGrpId 코드그룹 PK
     * @param cmmnCodeId 코드 PK
     * @return 코드
     * @throws BusinessException CODE_NOT_FOUND
     * <pre>
     *  [사용처] updateCode
     * </pre>
     */
    private Code findCode(Long codeGrpId, Long cmmnCodeId) {
        return commonCodeMapper.selectCode(codeGrpId, cmmnCodeId)
                .orElseThrow(() -> new BusinessException(CommonCodeErrorCode.CODE_NOT_FOUND));
    }

    /**
     * 메소드명 : findCodeGroup
     * 하는 일  : 코드그룹 1건을 조회하고 없으면 예외를 던진다.
     * @param codeGrpId 코드그룹 PK
     * @return 코드그룹
     * @throws BusinessException CODE_GROUP_NOT_FOUND
     * <pre>
     *  [사용처] 코드그룹·코드 서비스 메서드 전체
     * </pre>
     */
    private CodeGroup findCodeGroup(Long codeGrpId) {
        /*
         * Optional: "값이 있을 수도, 없을 수도 있음"을 표현하는 상자. null 체크를 빠뜨려 NullPointerException 이 나는 것을 막는다.
         * orElseThrow(() -> ...) : 값이 없으면 람다(() -> 예외 생성)가 만든 예외를 던진다.
         */
        return commonCodeMapper.selectCodeGroup(codeGrpId)
                .orElseThrow(() -> new BusinessException(CommonCodeErrorCode.CODE_GROUP_NOT_FOUND));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 코드그룹 목록(페이징)·상세·등록·수정·삭제. 중복 코드 등록과 사용 중 그룹 삭제를 업무 규칙으로 막는다.
 * - 데이터 흐름 : 요청 → Controller(@Valid 입력 검증) → Service(업무 규칙·트랜잭션) → Mapper → XML SQL → DB
 *                 → DB 모델 → 응답 DTO(Record) 변환 → CommonResponse 로 감싸 JSON 응답. 오류는 BusinessException → GlobalExceptionHandler.
 * - 개선 포인트 :
 *   1) 상세 코드(tb_cmmn_code) 등록·수정·삭제 API 는 아직 없다 → 같은 패턴으로 추가 필요.
 *   2) 공통코드는 자주 읽고 거의 바뀌지 않으므로, 조회가 많아지면 캐시(@Cacheable) 도입을 검토한다(변경 시 캐시 삭제 필수).
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) @Transactional : 메서드 안의 DB 작업을 "한 묶음"으로 처리한다. 중간에 RuntimeException 이 나면 앞의 작업까지 모두 취소된다.
 *    Spring 이 프록시(대리 객체)로 감싸서 동작하므로, 같은 클래스 안에서 this.메서드() 로 호출하면 트랜잭션이 적용되지 않는다.
 * 2) BusinessException + ErrorCode : 업무 오류는 if 로 확인 후 예외를 던지기만 하면 된다. try-catch 없이도
 *    GlobalExceptionHandler 가 HTTP 상태·오류 코드·메시지로 바꿔 응답하므로, Controller·Service 코드가 단순해진다.
 * ============================================================================
 */
