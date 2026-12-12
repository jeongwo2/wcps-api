package com.ruda.wcp.module.mywork.leave.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ruda.wcp.module.mywork.leave.model.LeaveRequest;

/** 휴가 신청 응답. applicantName 은 처리 대기 목록(관리자)에서 신청자를 보여 줄 때 사용한다. */
public record LeaveRequestResponse(Long id, String applicantName, String type, LocalDate startDate, LocalDate endDate,
        BigDecimal days, String reason, String status, String decidedBy, LocalDateTime decidedAt,
        String decisionComment, LocalDateTime createdAt) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(LeaveRequestResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param item 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static LeaveRequestResponse from(LeaveRequest item) {
        return new LeaveRequestResponse(item.getLeaveReqId(), item.getApplicantName(), item.getLeaveTypeCode(),
                item.getStartDate(), item.getEndDate(), item.getLeaveDays(), item.getReason(), item.getStatusCode(),
                item.getDecidedBy(), item.getDecidedAt(), item.getDecisionComment(), item.getCreatedAt());
    }
}
