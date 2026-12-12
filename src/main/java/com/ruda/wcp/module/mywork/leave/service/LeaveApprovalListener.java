package com.ruda.wcp.module.mywork.leave.service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.module.mywork.leave.dto.request.LeaveCreateRequest;
import com.ruda.wcp.module.platform.approval.event.ApprovalCompletedEvent;
import com.ruda.wcp.module.platform.approval.event.ApprovalSubmitEvent;
import com.ruda.wcp.module.platform.approval.event.ApprovalWithdrawnEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.mywork.leave.service.LeaveApprovalListener
 * 프로그램 목적: 휴가 신청에 연결된 전자결재가 최종 승인·반려되면 휴가 신청 상태를 자동 동기화한다.
 *  - 업무 설명: 결재 문서의 resourceType 이 LEAVE 이고 resourceId 가 휴가 신청 PK 일 때만 동작한다. 다른 유형은 무시한다.
 *  - 이벤트는 결재 처리와 같은 트랜잭션에서 실행된다(잔여 연차 부족이면 승인도 함께 롤백).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.22  WCPS    최초작성
 * ============================================================================
 */
@Slf4j
@Component // 결재 이벤트를 받는 Bean
@RequiredArgsConstructor
public class LeaveApprovalListener {

    private final LeaveService leaveService;

    /**
     * 메소드명 : onApprovalCompleted
     * 하는 일  : LEAVE 유형 결재가 끝나면 휴가 신청 상태를 동기화한다. 식별자가 숫자가 아니면 무시한다.
     * @param event 결재 완료 이벤트
     */
    @EventListener
    public void onApprovalCompleted(ApprovalCompletedEvent event) {
        if (!ApprovalCompletedEvent.RESOURCE_LEAVE.equals(event.resourceType()) || event.resourceId() == null) {
            return;
        }
        long leaveReqId;
        try {
            leaveReqId = Long.parseLong(event.resourceId().trim());
        } catch (NumberFormatException e) {
            log.warn("[연차] 결재 연결 식별자가 숫자가 아니어서 동기화하지 않습니다: aprvDocId={}", event.aprvDocId());
            return;
        }
        leaveService.applyApprovalResult(leaveReqId, event.approved(), event.comment());
    }

    /**
     * 메소드명 : onApprovalSubmitted
     * 하는 일  : 휴가 양식이 상신되면 같은 트랜잭션에서 휴가 신청을 만들고 결재 문서에 연결한다.
     *            잔여 연차 부족·기간 중복 등으로 신청이 실패하면 예외가 전파되어 상신도 함께 취소된다.
     * @param event 상신 이벤트(formData: type·startDate·endDate·reason)
     */
    @EventListener
    public void onApprovalSubmitted(ApprovalSubmitEvent event) {
        if (!ApprovalCompletedEvent.RESOURCE_LEAVE.equals(event.resourceType())) {
            return;
        }
        Map<String, Object> data = event.formData();
        try {
            String type = data.get("type") == null ? "ANNUAL" : String.valueOf(data.get("type"));
            String reason = data.get("reason") == null ? null : String.valueOf(data.get("reason"));
            LeaveCreateRequest request = new LeaveCreateRequest(type, LocalDate.parse(String.valueOf(data.get("startDate"))),
                    LocalDate.parse(String.valueOf(data.get("endDate"))), reason);
            event.linkResource(String.valueOf(leaveService.createForApproval(event.aprvDocId(), request)));
        } catch (DateTimeParseException e) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT); // 양식 입력값의 날짜 형식 오류
        }
    }

    /** 결재 문서가 회수되면 처리 전 휴가 신청을 취소한다. */
    @EventListener
    public void onApprovalWithdrawn(ApprovalWithdrawnEvent event) {
        if (!ApprovalCompletedEvent.RESOURCE_LEAVE.equals(event.resourceType()) || event.resourceId() == null) {
            return;
        }
        try {
            leaveService.cancelByApproval(Long.parseLong(event.resourceId().trim()));
        } catch (NumberFormatException e) {
            log.warn("[연차] 회수 연결 식별자가 숫자가 아니어서 취소하지 않습니다: aprvDocId={}", event.aprvDocId());
        }
    }
}
