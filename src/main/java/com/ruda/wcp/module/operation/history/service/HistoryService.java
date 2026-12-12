package com.ruda.wcp.module.operation.history.service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.operation.log.dto.request.LogSearchRequest;
import com.ruda.wcp.module.operation.history.HistoryErrorCode;
import com.ruda.wcp.module.operation.history.dto.request.TransferSearchRequest;
import com.ruda.wcp.module.operation.history.dto.response.DeptHistoryResponse;
import com.ruda.wcp.module.operation.history.dto.response.MasterChangeResponse;
import com.ruda.wcp.module.operation.history.dto.response.TransferResponse;
import com.ruda.wcp.module.operation.history.dto.response.UserHistoryResponse;
import com.ruda.wcp.module.operation.history.mapper.HistoryQueryMapper;
import com.ruda.wcp.shared.auth.AdministratorChecker;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.history.service.HistoryService
 * 프로그램 목적: 사용자 변경·조직 개편·부서 발령 이력 조회와 기준정보 변경 이력 조회·복원
 *  - 업무 설명: 최고관리자만 접근한다. 이력은 조회 전용이며 복원은 공통코드 수정 이력에만 지원한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HistoryService {

    private static final long MAX_PERIOD_DAYS = 366;
    private static final String TARGET_CODE = "CODE";
    private static final String ACTION_UPDATE = "UPDATE";

    private final HistoryQueryMapper historyQueryMapper;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getUserHistories
     * 하는 일  : 사용자 변경 이력을 검색·페이징 조회한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * <pre>
     *  [사용처] HistoryController.getUserHistories
     * </pre>
     */
    public PageResponse<UserHistoryResponse> getUserHistories(LogSearchRequest condition) {
        return search(condition, historyQueryMapper::countUserHistoryList, historyQueryMapper::selectUserHistoryList, UserHistoryResponse::from);
    }

    /**
     * 메소드명 : getDeptHistories
     * 하는 일  : 부서 변경 이력을 검색·페이징 조회한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * <pre>
     *  [사용처] HistoryController.getDeptHistories
     * </pre>
     */
    public PageResponse<DeptHistoryResponse> getDeptHistories(LogSearchRequest condition) {
        return search(condition, historyQueryMapper::countDeptHistoryList, historyQueryMapper::selectDeptHistoryList, DeptHistoryResponse::from);
    }

    /**
     * 메소드명 : getTransfers
     * 하는 일  : 인사 발령(전보) 이력을 검색·페이징 조회한다. 관리자만 조회할 수 있다.
     * @param condition 발령 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * @throws BusinessException COM_403
     * <pre>
     *  [사용처] HistoryController.getTransfers
     * </pre>
     */
    public PageResponse<TransferResponse> getTransfers(TransferSearchRequest condition) {
        administratorChecker.requireAdministrator();
        long totalCount = historyQueryMapper.countTransferList(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<TransferResponse> content = historyQueryMapper.selectTransferList(condition).stream().map(TransferResponse::from).toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /**
     * 메소드명 : getMasterChanges
     * 하는 일  : 마스터 데이터(공통코드·직급 등) 변경 이력을 검색·페이징 조회한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * <pre>
     *  [사용처] HistoryController.getMasterChanges
     * </pre>
     */
    public PageResponse<MasterChangeResponse> getMasterChanges(LogSearchRequest condition) {
        return search(condition, historyQueryMapper::countMasterChangeList, historyQueryMapper::selectMasterChangeList, MasterChangeResponse::from);
    }

    /**
     * 메소드명 : restoreMasterChange
     * 하는 일  : 공통코드 수정 이력을 이전 값(변경 전)으로 되돌린다. 되돌린 뒤 이력에 복원 완료를 표시한다
     * @throws BusinessException 이력 없음(HIS_001), 이미 복원(HIS_002), 복원 불가 이력(HIS_003), 대상 삭제됨(HIS_004), 코드값 중복(HIS_005)
     */
    @Transactional
    public void restoreMasterChange(Long changeHisId) {
        String loginId = administratorChecker.requireAdministrator();
        CamelHashMap history = historyQueryMapper.selectMasterChange(changeHisId);
        if (history == null) {
            throw new BusinessException(HistoryErrorCode.HISTORY_NOT_FOUND);
        }
        if (YesNo.Y.equals(history.getString("restoredYn"))) {
            throw new BusinessException(HistoryErrorCode.HISTORY_ALREADY_RESTORED);
        }
        // [주의] 복원은 현재 기준정보를 덮어쓰므로 서버가 복원 가능한 이력(공통코드 수정 + 변경 전 값 있음)만 처리한다
        String beforeJson = history.getString("beforeVal");
        if (!TARGET_CODE.equals(history.getString("targetCode")) || !ACTION_UPDATE.equals(history.getString("actionCode"))
                || history.getLong("refId") == null || beforeJson == null || !JsonUtils.isValidJson(beforeJson)) {
            throw new BusinessException(HistoryErrorCode.HISTORY_NOT_RESTORABLE);
        }
        Map<String, Object> before = JsonUtils.toMap(beforeJson);
        CamelHashMap current = historyQueryMapper.selectCodeForRestore(history.getLong("refId"));
        if (current == null) {
            throw new BusinessException(HistoryErrorCode.RESTORE_TARGET_MISSING);
        }
        String codeVal = String.valueOf(before.get("codeVal"));
        if (historyQueryMapper.countDuplicateCodeValue(current.getLong("codeGrpId"), codeVal, history.getLong("refId")) > 0) {
            throw new BusinessException(HistoryErrorCode.RESTORE_CONFLICT);
        }
        Integer sortOrdr = before.get("sortOrdr") instanceof Number number ? number.intValue() : null;
        if (sortOrdr == null) {
            throw new BusinessException(HistoryErrorCode.HISTORY_NOT_RESTORABLE);
        }
        historyQueryMapper.restoreCode(history.getLong("refId"), codeVal, String.valueOf(before.get("codeNm")), sortOrdr,
                String.valueOf(before.get("useYn")), loginId);
        historyQueryMapper.markRestored(changeHisId, loginId);
    }

    /** 이력 조회의 공통 흐름: 관리자 확인 → 기간 검증 → 건수 → 목록 변환 */
    private <T> PageResponse<T> search(LogSearchRequest condition, Function<LogSearchRequest, Long> counter,
            Function<LogSearchRequest, List<CamelHashMap>> selector, Function<CamelHashMap, T> converter) {
        administratorChecker.requireAdministrator();
        if (condition.getFromDate() != null && condition.getToDate() != null
                && !DateTimeUtils.isValidPeriod(condition.getFromDate(), condition.getToDate(), MAX_PERIOD_DAYS)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        long totalCount = counter.apply(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<T> content = selector.apply(condition).stream().map(converter).toList();
        return PageResponse.of(content, totalCount, condition);
    }
}

/* ============================================================================
 * [코드 리뷰] 이력 조회·복원 서비스. 데이터 흐름: 관리자 확인 → 이력 목록 조회(공통 search) / 기준정보 이력 복원은 공통코드 수정 이력만.
 * - 복원은 변경 전 값(JSON)을 현재 공통코드에 덮어쓰고 이력에 복원됨으로 표시한다. 이미 복원된 이력·복원 불가 이력·코드값 중복은 거부한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 조회 공통화: 이력 종류마다 건수·목록 함수만 다르므로 함수를 인자로 받는 search 한 곳에서 처리해 중복을 줄인다.
 * 2) 복원 가능 검사: 덮어쓰기 전에 대상 존재·중복·이력 형식을 서버가 모두 확인한다.
 * ============================================================================
 */
