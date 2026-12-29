package com.ruda.wcp.global.audit;

import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.logging.TraceIdFilter;
import com.ruda.wcp.global.util.CamelHashMap;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.audit.LogRecorder
 * 프로그램 목적: 업무 공통 DB 로그 기록 창구. 시스템 로그(tb_sys_log)와 개인정보 접근 이력(tb_indvdl_info_inq_his)을
 *               여러 모듈이 같은 방식으로 남기도록 한 곳에 모은다.
 *  - 업무 설명: 시스템 로그는 실패해도 요청을 계속 진행(부가 기능), 개인정보 접근 이력은 법적 기록이라 실패하면 처리를 막는다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) recordSysLog: 시스템 로그(실패 시 경고만)  2) recordPersonalDataAccess: 접근 이력(실패 시 403)
 * 코딩 순서 : ① CamelHashMap 으로 파라미터 구성(전용 모델 클래스 없음) → ② LogMapper 호출 → ③ 결과 처리
 *  - 책임      : 시스템 로그·개인정보 접근 이력 DB 기록 단일 창구 (실패 정책 포함)
 *  - 허용 의존 : global(exception·logging·util), global.audit.LogMapper / module 참조 금지
 *  - 사용처    : recordSysLog → SysLogInterceptor / recordPersonalDataAccess → UserService, EmployeeService
 *  - 변경 영향 : SysLogInterceptor(모든 API), UserService·EmployeeService(개인정보 조회·내보내기) - 개인정보 이력 실패 시 업무 처리 차단(403)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.12  WCPS    최초작성 (global SysLogRecorder + UserService 접근 이력 기록을 통합)
 * ============================================================================
 */
@Slf4j
@Component // 공통 Bean 등록 → 업무 Service·인터셉터가 주입받아 사용
@RequiredArgsConstructor // final 필드 생성자 주입
public class LogRecorder {

    /** 목록·다건 작업의 접근 이력 대상 식별값 (건수는 사유에 기록). */
    public static final String TARGET_LIST = "LIST";

    /** 시스템 로그 구분 코드 (tb_sys_log.log_type_code) */
    public static final String SYS_LOG_START = "START";
    public static final String SYS_LOG_END = "END";
    public static final String SYS_LOG_ERROR = "ERROR";
    /** 오류 행의 최초 조치 상태 */
    public static final String PROCESS_OPEN = "OPEN";

    private final LogMapper logMapper;
    /** 인증 시도 결과만 기록한다. 비밀번호·해시·헤더·본문은 입력받지 않는다. */
    public void recordLogin(Long userId, String loginId, String result, String clientIp) {
        logMapper.insertLoginHistory(new CamelHashMap().set("userId", userId).set("loginId", loginId)
                .set("result", result).set("clientIp", clientIp).set("traceId", TraceIdFilter.currentTraceId()));
    }

    /**
     * 메소드명 : recordSysLog
     * 하는 일  : 시스템 로그 1행 기록. 업무 트랜잭션 밖에서 자동 커밋되며, DB 오류는 경고 로그만 남기고 삼킨다
     * @param sysLog 기록 항목 (키: traceId, logTypeCode, reqUrl, httpMethod, httpStatus, elapsedMs, connectIp, errorCode,
     *               exceptionClass, logCntnt, processStatusCode, createdBy)
     * <pre>
     *  [사용처] SysLogInterceptor (API 요청 시작·종료·오류)
     * </pre>
     */
    // TODO:[개선안] 요청마다 INSERT 2회 → 트래픽이 늘면 비동기 큐(배치 INSERT)와 보관 기간 삭제 배치를 둔다
    public void recordSysLog(CamelHashMap sysLog) {
        try {
            logMapper.insertSysLog(sysLog);
        } catch (DataAccessException e) {
            // [주의] 로그 저장 실패가 업무 실패로 번지지 않게 삼킨다. 요청 내용(개인정보 가능)은 남기지 않고 구분·원인 타입만 기록
            log.warn("System log insert failed: type={}, cause={}", sysLog.getString("logTypeCode"), e.getClass().getSimpleName());
        }
    }

    /**
     * 메소드명 : recordPersonalDataAccess
     * 하는 일  : 개인정보 접근 이력 1행 기록 (traceId 는 현재 요청 값 자동 사용). 0건이면 이력 누락이므로 처리를 막는다
     * @param loginId     수행자 로그인 ID
     * @param targetType  대상 유형 (USER 등)
     * @param targetId    대상 식별값 (PK 또는 다건이면 LIST)
     * @param actionCode  행위 코드 (VIEW, EXPORT, UNLOCK 등)
     * @param purposeDesc 업무 목적·사유
     * @param clientIp    접속 IP
     * @throws BusinessException COM_403 수행자 확인 불가
     * <pre>
     *  [사용처] UserService, EmployeeService (개인정보 조회·내보내기·잠금 해제)
     * </pre>
     */
    public void recordPersonalDataAccess(String loginId, String targetType, String targetId, String actionCode,
            String purposeDesc, String clientIp) {
        CamelHashMap accessLog = new CamelHashMap()
                .set("loginId", loginId)
                .set("targetType", targetType)
                .set("targetId", targetId)
                .set("actionCode", actionCode)
                .set("purposeDesc", purposeDesc)
                .set("connectIp", clientIp)
                .set("traceId", TraceIdFilter.currentTraceId());
        if (logMapper.insertPersonalDataAccessLog(accessLog) == 0) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
    }
}

/* ============================================================================
 * [코드 리뷰] 공통 로그 기록 모듈. 데이터 흐름: 인터셉터·Service → LogRecorder → LogMapper(CamelHashMap) → tb_sys_log (log_cat_cd 분류별).
 * - 재사용 공통 모듈: CamelHashMap(set 체이닝 파라미터), TraceIdFilter.currentTraceId, PlatformSql.wcpSysId(XML)
 * - TODO:[개선안] 메뉴 식별 체계 확정 후 개인정보 접근 이력에 menu_id 기록
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 실패 정책 분리 : 같은 "로그"라도 시스템 로그는 없어도 업무가 가능하지만, 개인정보 접근 이력은 법적 의무라 없으면 처리를 막는다.
 * 2) CamelHashMap 파라미터 : INSERT 1회용 값 묶음은 전용 클래스 대신 Map 으로 넘긴다. #{log.키} 로 그대로 바인딩된다.
 * ============================================================================
 */
