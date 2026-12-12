package com.ruda.wcp.module.operation.log.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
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
import com.ruda.wcp.module.operation.log.dto.request.ErrorLogStatusRequest;
import com.ruda.wcp.module.operation.log.dto.request.LogSearchRequest;
import com.ruda.wcp.module.operation.log.dto.response.AccessDenialResponse;
import com.ruda.wcp.module.operation.log.dto.response.AuthorityHistoryResponse;
import com.ruda.wcp.module.operation.log.dto.response.ErrorLogResponse;
import com.ruda.wcp.module.operation.log.dto.response.LoginHistoryResponse;
import com.ruda.wcp.module.operation.log.dto.response.PersonalAccessLogResponse;
import com.ruda.wcp.module.operation.log.dto.response.UsageStatsResponse;
import com.ruda.wcp.module.operation.log.mapper.OperationLogMapper;
import com.ruda.wcp.shared.auth.AdministratorChecker;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.log.service.OperationLogService
 * 프로그램 목적: 운영·감사 이력(접속·개인정보 접근·오류·접근 거부·권한 변경) 조회와 오류 로그 조치 상태 변경
 *  - 업무 설명: 감사 자료이므로 모든 조회·변경에 최고관리자 확인을 요구한다. 이력 자체는 수정·삭제 API 를 두지 않는다.
 * -----------------------------------------------------------------------
 * 주요 기능 : [2 단계] 5종 이력 조회(공통 흐름), 오류 로그 조치 상태 변경
 * 코딩 순서 : ① 관리자 확인 → ② 조회기간 검증 → ③ 건수 0 이면 조기 반환 → ④ 목록 변환
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true) // 기본은 읽기 전용
public class OperationLogService {

    /** 조회 기간 상한(일). 큰 기간 조회로 로그 테이블 전체를 훑는 것을 막는다 */
    private static final long MAX_PERIOD_DAYS = 366;
    /** 이용 순위에 보여줄 요청 경로 수 */
    private static final int TOP_PATH_LIMIT = 5;

    private final OperationLogMapper operationLogMapper;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getLoginHistories
     * 하는 일  : 로그인 이력(성공·실패)을 검색·페이징 조회한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * <pre>
     *  [사용처] OperationLogController.getLoginHistories
     * </pre>
     */
    public PageResponse<LoginHistoryResponse> getLoginHistories(LogSearchRequest condition) {
        return search(condition, operationLogMapper::countLoginHistoryList, operationLogMapper::selectLoginHistoryList,
                LoginHistoryResponse::from);
    }

    /**
     * 메소드명 : getPersonalAccessLogs
     * 하는 일  : 개인정보 접근 이력을 검색·페이징 조회한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * <pre>
     *  [사용처] OperationLogController.getPersonalAccessLogs
     * </pre>
     */
    public PageResponse<PersonalAccessLogResponse> getPersonalAccessLogs(LogSearchRequest condition) {
        return search(condition, operationLogMapper::countPersonalAccessLogList,
                operationLogMapper::selectPersonalAccessLogList, PersonalAccessLogResponse::from);
    }

    /**
     * 메소드명 : getErrorLogs
     * 하는 일  : 시스템 오류 로그를 검색·페이징 조회한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * <pre>
     *  [사용처] OperationLogController.getErrorLogs
     * </pre>
     */
    public PageResponse<ErrorLogResponse> getErrorLogs(LogSearchRequest condition) {
        return search(condition, operationLogMapper::countErrorLogList, operationLogMapper::selectErrorLogList,
                ErrorLogResponse::from);
    }

    /**
     * 메소드명 : getAccessDenials
     * 하는 일  : 접근 거부(403) 이력을 검색·페이징 조회한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * <pre>
     *  [사용처] OperationLogController.getAccessDenials
     * </pre>
     */
    public PageResponse<AccessDenialResponse> getAccessDenials(LogSearchRequest condition) {
        return search(condition, operationLogMapper::countAccessDenialList, operationLogMapper::selectAccessDenialList,
                AccessDenialResponse::from);
    }

    /**
     * 메소드명 : getAuthorityHistories
     * 하는 일  : 권한 변경 이력을 검색·페이징 조회한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * <pre>
     *  [사용처] OperationLogController.getAuthorityHistories
     * </pre>
     */
    public PageResponse<AuthorityHistoryResponse> getAuthorityHistories(LogSearchRequest condition) {
        return search(condition, operationLogMapper::countAuthorityHistoryList,
                operationLogMapper::selectAuthorityHistoryList, AuthorityHistoryResponse::from);
    }

    /**
     * 메소드명 : getUsageStats
     * 하는 일  : 최근 N일(오늘 포함)의 일별 접속자·요청·오류와 요청 경로 이용 순위(상위 5개)를 집계한다. 기록이 없는 날은 0 으로 채운다
     * @param days 집계 일수(1~90, Controller 에서 검증)
     */
    public UsageStatsResponse getUsageStats(int days) {
        administratorChecker.requireAdministrator();
        LocalDate today = DateTimeUtils.today();
        LocalDate from = today.minusDays(days - 1L);
        Map<LocalDate, Long> visitors = new HashMap<>();
        operationLogMapper.selectDailyVisitors(from).forEach(row -> visitors.put(row.getLocalDate("statDate"), row.getLong("cnt", 0L)));
        Map<LocalDate, CamelHashMap> requests = new HashMap<>();
        operationLogMapper.selectDailyRequests(from).forEach(row -> requests.put(row.getLocalDate("statDate"), row));
        List<UsageStatsResponse.Daily> daily = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            LocalDate date = from.plusDays(i);
            CamelHashMap request = requests.get(date);
            daily.add(new UsageStatsResponse.Daily(date, visitors.getOrDefault(date, 0L),
                    request == null ? 0L : request.getLong("requestCnt", 0L), request == null ? 0L : request.getLong("errorCnt", 0L)));
        }
        List<UsageStatsResponse.PathRank> top = operationLogMapper.selectTopPaths(from, TOP_PATH_LIMIT).stream()
                .map(row -> new UsageStatsResponse.PathRank(row.getString("reqUrl"), row.getLong("cnt", 0L))).toList();
        return new UsageStatsResponse(List.copyOf(daily), top);
    }

    /**
     * 메소드명 : updateErrorLogStatus
     * 하는 일  : 오류 로그 조치 상태 변경(OPEN/IN_PROGRESS/CLOSED). 변경자는 로그인 ID 로 남긴다
     * @param sysLogId 오류 로그 PK
     * @param request 변경할 조치 상태
     * @throws BusinessException 관리자가 아니면 403, 대상이 없거나 오류(ERROR) 로그가 아니면 404
     */
    @Transactional
    public void updateErrorLogStatus(Long sysLogId, ErrorLogStatusRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        if (operationLogMapper.updateErrorLogStatus(sysLogId, request.getProcessStatusCode(), loginId) == 0) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
    }

    /** 5종 조회의 공통 흐름: 관리자 확인 → 기간 검증 → 건수 → 목록 변환 */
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
 * [코드 리뷰] 운영·감사 로그 서비스. 데이터 흐름: 관리자 확인 → 접속·개인정보 접근·오류·접근 거부·권한 변경 이력 조회 / 오류 로그 조치 상태만 변경.
 * - 감사 자료이므로 이력 수정·삭제 API 는 없다. 개인정보 이력은 조회 자체도 관리자만 가능하다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 감사 로그의 불변성: 기록된 로그를 지우거나 고칠 수 없어야 증거로 쓸 수 있다.
 * 2) 조회 공통화: 로그 종류별 건수·목록 조회를 search 한 곳에서 처리한다.
 * ============================================================================
 */
