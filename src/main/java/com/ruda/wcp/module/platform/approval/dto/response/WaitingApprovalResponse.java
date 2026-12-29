package com.ruda.wcp.module.platform.approval.dto.response;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/* 파일명: WaitingApprovalResponse.java
 * 목적: 결재 대기함 한 건의 응답. 기존 결재 응답(ApprovalResponse)을 그대로 펼치고, 대기함 구분용 값 3개를 더한다.
 * 주요 기능: lineRole(APPROVAL 결재 / AGREE 합의), proxy(대결 여부), delayed(지연 여부)
 * 변경이력: 2026.12.23 대기함 구분 칩(합의·대결·지연)이 운영 API 에서도 동작하도록 신규 작성.
 */
public record WaitingApprovalResponse(
        @JsonUnwrapped ApprovalResponse approval,
        String lineRole,
        boolean proxy,
        boolean delayed,
        Long proxyOwnerId) {
}

/* [코드 리뷰] JsonUnwrapped 로 기존 필드 위치를 유지해 화면의 기존 사용 코드가 깨지지 않는다.
 * [초보자 핵심 개념] 응답에 값을 더할 때 기존 DTO 를 고치지 않고 감싸면 다른 API 에 영향이 없다.
 */
