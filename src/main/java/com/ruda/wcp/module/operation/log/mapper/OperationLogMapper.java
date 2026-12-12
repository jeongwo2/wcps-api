package com.ruda.wcp.module.operation.log.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.operation.log.dto.request.LogSearchRequest;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.log.mapper.OperationLogMapper
 * 프로그램 목적: 이력·로그 조회 SQL 연결 (SQL: resources/mapper/operation/log/OperationLogMapper.xml)
 *  - 조인 조회라 결과를 CamelHashMap 으로 받아 Service 에서 응답 DTO 로 변환한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface OperationLogMapper {

    /**
     * 메소드명 : selectLoginHistoryList
     * 하는 일  : Login History 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] OperationLogService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectLoginHistoryList(LogSearchRequest condition);

    /**
     * 메소드명 : countLoginHistoryList
     * 하는 일  : Login History 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] OperationLogService 에서 호출
     * </pre>
     */
    long countLoginHistoryList(LogSearchRequest condition);

    /**
     * 메소드명 : selectPersonalAccessLogList
     * 하는 일  : Personal Access Log 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] OperationLogService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectPersonalAccessLogList(LogSearchRequest condition);

    /**
     * 메소드명 : countPersonalAccessLogList
     * 하는 일  : Personal Access Log 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] OperationLogService 에서 호출
     * </pre>
     */
    long countPersonalAccessLogList(LogSearchRequest condition);

    /**
     * 메소드명 : selectErrorLogList
     * 하는 일  : Error Log 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] OperationLogService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectErrorLogList(LogSearchRequest condition);

    /**
     * 메소드명 : countErrorLogList
     * 하는 일  : Error Log 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] OperationLogService 에서 호출
     * </pre>
     */
    long countErrorLogList(LogSearchRequest condition);

    /**
     * 메소드명 : updateErrorLogStatus
     * 하는 일  : Error Log Status 수정 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param sysLogId SQL #{sysLogId} 에 바인딩되는 값
     * @param processStatusCode SQL #{processStatusCode} 에 바인딩되는 값
     * @param updatedBy SQL #{updatedBy} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] OperationLogService 에서 호출
     * </pre>
     */
    int updateErrorLogStatus(@Param("sysLogId") Long sysLogId, @Param("processStatusCode") String processStatusCode,
            @Param("updatedBy") String updatedBy);

    List<CamelHashMap> selectAccessDenialList(LogSearchRequest condition);

    long countAccessDenialList(LogSearchRequest condition);

    List<CamelHashMap> selectAuthorityHistoryList(LogSearchRequest condition);

    List<CamelHashMap> selectDailyVisitors(@Param("fromDate") java.time.LocalDate fromDate);

    List<CamelHashMap> selectDailyRequests(@Param("fromDate") java.time.LocalDate fromDate);

    List<CamelHashMap> selectTopPaths(@Param("fromDate") java.time.LocalDate fromDate, @Param("limit") int limit);

    long countAuthorityHistoryList(LogSearchRequest condition);
}
