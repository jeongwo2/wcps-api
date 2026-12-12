package com.ruda.wcp.module.system.application.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;

/**
 * 시스템별 운영 기준 현황 (사용 중 건수 기준). 화면의 "연결된 운영 기준 현황" 카드에 표시한다.
 *  - 집계는 실제 FK(sys_id)와 사용 상태(use_yn = 'Y') 기준이며, 미사용·삭제된 하위 데이터는 세지 않는다.
 *
 * @param securityPolicyCount 보안 정책 수 (tb_sec_policy)
 * @param systemConfigCount   시스템 설정 수 (tb_sys_config)
 * @param roleGroupCount      권한그룹 수 (tb_author_grp)
 */
public record SystemOperationSummaryResponse(
        long securityPolicyCount,
        long systemConfigCount,
        long roleGroupCount) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(SystemOperationSummaryResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static SystemOperationSummaryResponse from(CamelHashMap row) {
        return new SystemOperationSummaryResponse(
                row.getLong("securityPolicyCount"),
                row.getLong("systemConfigCount"),
                row.getLong("roleGroupCount"));
    }
}
