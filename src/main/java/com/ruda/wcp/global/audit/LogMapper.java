package com.ruda.wcp.global.audit;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.audit.LogMapper
 * 프로그램 목적: 시스템 로그·개인정보 접근 이력 INSERT SQL 연결 (SQL: resources/mapper/global/audit/LogMapper.xml)
 *  - 파라미터  : CamelHashMap (키 camelCase, #{log.키} 바인딩) - 전용 모델 클래스를 만들지 않는다.
 *  - 책임      : 통합 로그 tb_sys_log INSERT (log_cat_cd: ERR 요청·오류 / PII 개인정보 접근 / ACCESS 로그인)
 *  - 허용 의존 : global.util
 *  - 사용처    : LogRecorder 만 호출한다 (업무 Mapper·Service 에서 직접 호출 금지)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.12  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface LogMapper {
    int insertLoginHistory(@Param("log") CamelHashMap log);

    /** 요청·오류 로그(tb_sys_log, log_cat_cd=ERR) 1행. */
    int insertSysLog(@Param("log") CamelHashMap log);

    /** 개인정보 접근 이력(tb_sys_log, log_cat_cd=PII) 1행. 수행자·시스템이 없으면 0. */
    int insertPersonalDataAccessLog(@Param("log") CamelHashMap log);
}
