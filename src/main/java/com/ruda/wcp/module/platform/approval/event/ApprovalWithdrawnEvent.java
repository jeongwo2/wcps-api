package com.ruda.wcp.module.platform.approval.event;

/** 기안자가 결재 문서를 회수했을 때 원천 업무(예: 휴가 신청)가 함께 취소되도록 알리는 이벤트(같은 트랜잭션). */
public record ApprovalWithdrawnEvent(Long aprvDocId, String resourceType, String resourceId) {
}
