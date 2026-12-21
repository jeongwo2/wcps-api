package com.ruda.wcp.module.system.userleave.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.userleave.dto.response.LeaveResponse
 * 프로그램 목적: 휴직·복직·퇴사 신청 1건 응답 (사원·부서 정보 조인 결과)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.17  WCPS    최초작성
 * ============================================================================
 */
public record LeaveResponse(
        Long leaveId,
        Long userId,
        String loginId,
        String userNm,
        String deptNm,
        String leaveTypeCode,
        String reasonCode,
        String reasonDetail,
        LocalDate startDate,
        LocalDate endDate,
        String statusCode,
        LocalDateTime decidedAt,
        String decidedBy,
        LocalDateTime createdAt) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(LeaveResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static LeaveResponse from(CamelHashMap row) {
        return new LeaveResponse(row.getLong("leaveId"), row.getLong("userId"), row.getString("loginId"), row.getString("userNm"),
                row.getString("deptNm"), row.getString("leaveTypeCode"), row.getString("reasonCode"), row.getString("reasonDetail"),
                row.getLocalDate("startDate"), row.getLocalDate("endDate"), row.getString("statusCode"),
                row.getLocalDateTime("decidedAt"), row.getString("decidedBy"), row.getLocalDateTime("createdAt"));
    }
}
