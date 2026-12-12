package com.ruda.wcp.module.auth.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.module.auth.model.AccountRequest;

/**
 * 관리자 요청 목록. 개인정보는 목록에서 마스킹하고 상세 조회에서만 노출한다.
 */
public record AccountRequestListResponse(
        Long authRequestId,
        String requestTypeCode,
        String applicantNameMasked,
        String emailMasked,
        String statusCode,
        LocalDateTime createdAt) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(AccountRequestListResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param request 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static AccountRequestListResponse from(AccountRequest request) {
        return new AccountRequestListResponse(
                request.getAuthRequestId(),
                request.getRequestTypeCode(),
                MaskingUtils.maskName(request.getApplicantName()),
                MaskingUtils.maskEmail(request.getEmail()),
                request.getStatusCode(),
                request.getCreatedAt());
    }
}
