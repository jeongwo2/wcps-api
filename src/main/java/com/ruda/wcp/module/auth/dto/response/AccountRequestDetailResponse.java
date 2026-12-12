package com.ruda.wcp.module.auth.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.module.auth.model.AccountRequest;

/**
 * 관리자에게만 반환하는 계정 요청 상세. 상세 조회는 개인정보 접근 이력에 기록한다.
 */
public record AccountRequestDetailResponse(
        Long authRequestId,
        String requestTypeCode,
        String applicantName,
        String loginId,
        String departmentName,
        String email,
        String mobileNo,
        String message,
        String statusCode,
        String adminComment,
        LocalDateTime createdAt,
        LocalDateTime processedAt) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(AccountRequestDetailResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param request 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static AccountRequestDetailResponse from(AccountRequest request) {
        return new AccountRequestDetailResponse(
                request.getAuthRequestId(),
                request.getRequestTypeCode(),
                request.getApplicantName(),
                request.getLoginId(),
                request.getDepartmentName(),
                request.getEmail(),
                request.getMobileNo(),
                request.getMessage(),
                request.getStatusCode(),
                request.getAdminComment(),
                request.getCreatedAt(),
                request.getProcessedAt());
    }
}
