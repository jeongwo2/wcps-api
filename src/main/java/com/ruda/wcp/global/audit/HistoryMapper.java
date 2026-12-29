package com.ruda.wcp.global.audit;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.audit.HistoryMapper
 * 프로그램 목적: 이력 INSERT SQL 연결(사용자 변경·조직 개편·기준정보 변경은 tb_master_change_his 한 테이블에 target_code 로 구분, 부서 발령은 tb_user_transfer) (SQL: resources/mapper/global/audit/HistoryMapper.xml)
 *  - 파라미터  : CamelHashMap 1개 (키 camelCase, XML 에서 #{his.키} 바인딩). 컬럼이 늘어도 시그니처가 바뀌지 않는다.
 *                키 목록은 아래 메서드 주석과 XML 쿼리 첫 줄 주석에 같이 적는다. (LogMapper 와 같은 방식)
 *  - 대상 테이블: tb_master_change_his(USER 사용자 변경 · DEPT 조직 개편 · CODE/POSITION/ORG 기준정보) · tb_user_transfer(발령)
 *  - 사용처    : HistoryRecorder 만 호출한다. 업무 Mapper 에 이력 INSERT 를 따로 만들지 않는다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * 2026.11.20  WCPS    @Param 7~9개 나열 → CamelHashMap 1개 (유지보수성 개선, LogMapper 와 통일)
 * ============================================================================
 */
@Mapper // MyBatis Mapper 인터페이스 등록 (XML namespace 와 연결)
public interface HistoryMapper {

    /** 사용자 변경 이력(tb_master_change_his, target_code USER). 키: userId, actionCode, detail, connectIp, loginId */
    int insertUserHistory(@Param("his") CamelHashMap his);

    /** 조직 개편 이력(tb_master_change_his, target_code DEPT). 키: deptId, deptCode, deptNm, actionCode, beforeVal, afterVal, reason, loginId */
    int insertDeptHistory(@Param("his") CamelHashMap his);

    /** 부서 발령 이력(tb_user_transfer). 키: userId, typeCode, effectiveDate, fromDeptId, toDeptId, fromPos, toPos, statusCode, loginId */
    int insertUserTransfer(@Param("his") CamelHashMap his);

    /** 기준정보 변경 이력(tb_master_change_his). 키: targetCode, targetKey, refId, actionCode, beforeVal, afterVal, loginId */
    int insertMasterChange(@Param("his") CamelHashMap his);

    long countResourceHistory(@Param("targetCode") String targetCode, @Param("refId") Long refId,
            @Param("targetKey") String targetKey);

    List<CamelHashMap> selectResourceHistory(@Param("targetCode") String targetCode, @Param("refId") Long refId,
            @Param("targetKey") String targetKey, @Param("page") PageCondition page);
}

/* ============================================================================
 * [코드 리뷰] 이력 INSERT 연결 인터페이스. 데이터 흐름: HistoryRecorder(CamelHashMap 구성) → HistoryMapper → XML INSERT.
 * - 키 이름은 HistoryRecorder 와 XML 에 같이 쓰이므로 바꿀 때 세 곳(Recorder·Mapper 주석·XML)을 함께 고친다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) @Param : XML 에서 부르는 이름을 정한다. his 로 정하면 #{his.userId} 로 Map 의 값을 꺼낸다.
 * 2) 파라미터 객체화 : 값이 많은 메서드는 낱개 인자 대신 묶음 하나로 받으면 순서 실수와 시그니처 변경을 줄인다.
 * ============================================================================
 */
