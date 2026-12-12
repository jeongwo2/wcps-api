package com.ruda.wcp.module.operation.check.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.operation.check.OpsCheckErrorCode;
import com.ruda.wcp.module.operation.check.dto.request.OpsCheckSearchRequest;
import com.ruda.wcp.module.operation.check.dto.response.OpsCheckResponse;
import com.ruda.wcp.module.operation.check.mapper.OpsCheckMapper;
import com.ruda.wcp.shared.auth.AdministratorChecker;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.check.service.OpsCheckService
 * 프로그램 목적: 백업·정합성 점검 항목 조회와 점검 실행
 *  - 업무 설명: 최고관리자만 접근한다. 정합성 점검은 읽기 전용 SQL 이며 데이터를 고치지 않는다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OpsCheckService {

    private static final String TYPE_BACKUP = "BACKUP";
    private static final String RESULT_OK = "OK";
    private static final String RESULT_WARN = "WARN";
    private static final String RESULT_NG = "NG";

    // 점검 코드 → 정합성 점검 로직 (점검 코드는 DB 에 등록되고, 로직은 코드로 구현한다)
    private static final String CODE_USER_DEPT = "USER_DEPT";
    private static final String CODE_MENU_AUTH = "MENU_AUTH";
    private static final String CODE_CODE_REF = "CODE_REF";

    private final OpsCheckMapper opsCheckMapper;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getChecks
     * 하는 일  : 운영 점검 목록을 검색·페이징 조회한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * @throws BusinessException COM_403
     * <pre>
     *  [사용처] OpsCheckController.getChecks
     * </pre>
     */
    public PageResponse<OpsCheckResponse> getChecks(OpsCheckSearchRequest condition) {
        administratorChecker.requireAdministrator();
        long totalCount = opsCheckMapper.countCheckList(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<OpsCheckResponse> content = opsCheckMapper.selectCheckList(condition).stream().map(OpsCheckResponse::from).toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /**
     * 메소드명 : run
     * 하는 일  : 점검을 실행한다. 정합성 점검은 즉시 SQL 로 점검해 결과를 저장하고,
     *            백업 점검은 서버가 백업을 직접 수행할 수 없으므로 실행 요청만 기록한다(백업 실행기가 처리 후 결과를 갱신)
     * @throws BusinessException 대상 없음(CHK_001), 미사용(CHK_002), 점검 로직 없음(CHK_003)
     */
    @Transactional
    public OpsCheckResponse run(Long checkId) {
        String loginId = administratorChecker.requireAdministrator();
        CamelHashMap check = findCheck(checkId);
        if (!YesNo.Y.equals(check.getString("useYn"))) {
            throw new BusinessException(OpsCheckErrorCode.CHECK_NOT_RUNNABLE);
        }
        if (TYPE_BACKUP.equals(check.getString("checkTypeCode"))) {
            opsCheckMapper.requestRun(checkId, loginId);
        } else {
            Outcome outcome = inspect(check.getString("checkCode"));
            opsCheckMapper.saveCheckResult(checkId, outcome.result(), outcome.detail(), loginId);
        }
        return OpsCheckResponse.from(findCheck(checkId));
    }

    /** 점검 코드별 정합성 점검. 이상(참조 깨짐)은 NG, 주의(누락·불일치 가능)는 WARN, 문제 없으면 OK */
    private Outcome inspect(String checkCode) {
        return switch (checkCode) {
            case CODE_USER_DEPT -> {
                long missing = opsCheckMapper.countUsersWithMissingDept();
                long none = opsCheckMapper.countUsersWithoutDept();
                if (missing > 0) {
                    yield new Outcome(RESULT_NG, "존재하지 않는 부서를 가리키는 사용자 " + missing + "건");
                }
                yield none > 0 ? new Outcome(RESULT_WARN, "소속 부서가 없는 사용자 " + none + "건") : new Outcome(RESULT_OK, "불일치 0건");
            }
            case CODE_MENU_AUTH -> {
                long count = opsCheckMapper.countMenusWithoutPermission();
                yield count > 0 ? new Outcome(RESULT_NG, "권한 없는 메뉴 " + count + "건") : new Outcome(RESULT_OK, "불일치 0건");
            }
            case CODE_CODE_REF -> {
                long orphan = opsCheckMapper.countCodesWithoutGroup();
                long inactive = opsCheckMapper.countActiveCodesInInactiveGroup();
                if (orphan > 0) {
                    yield new Outcome(RESULT_NG, "소속 그룹이 없는 공통코드 " + orphan + "건");
                }
                yield inactive > 0 ? new Outcome(RESULT_WARN, "미사용 그룹의 사용 중 공통코드 " + inactive + "건") : new Outcome(RESULT_OK, "불일치 0건");
            }
            default -> throw new BusinessException(OpsCheckErrorCode.CHECK_NOT_SUPPORTED);
        };
    }

    /**
     * 메소드명 : findCheck
     * 하는 일  : 운영 점검 1건을 조회하고 없으면 예외를 던진다.
     * @param checkId 점검 PK
     * @return 점검
     * @throws BusinessException CHECK_NOT_FOUND
     * <pre>
     *  [사용처] 점검 수정·삭제
     * </pre>
     */
    private CamelHashMap findCheck(Long checkId) {
        return opsCheckMapper.selectCheck(checkId).orElseThrow(() -> new BusinessException(OpsCheckErrorCode.CHECK_NOT_FOUND));
    }

    /** 점검 결과(결과 코드 + 상세 문구) */
    private record Outcome(String result, String detail) {
    }
}

/* ============================================================================
 * [코드 리뷰] 운영 점검 서비스. 데이터 흐름: 관리자 확인 → 사용 중 확인 → 유형별 처리(백업=요청 기록, 정합성=inspect) → 결과·상세 기록.
 * - 백업 유형은 실행 요청만 기록하고, 정합성 점검은 점검 코드별 읽기 전용 로직(NG·WARN·OK)을 실행해 결과를 저장한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 읽기 전용 점검: 점검은 조회만 하고 수정하지 않아 운영 데이터가 변하지 않는다.
 * 2) 서버가 정한 점검만 실행: 화면 입력으로 SQL 이 정해지지 않고 서버의 점검 코드로만 분기한다.
 * ============================================================================
 */
