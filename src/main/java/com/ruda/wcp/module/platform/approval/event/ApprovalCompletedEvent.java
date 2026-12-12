package com.ruda.wcp.module.platform.approval.event;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.platform.approval.event.ApprovalCompletedEvent
 * 프로그램 목적: 결재 문서가 최종 승인·반려로 끝났음을 업무 모듈에 알리는 이벤트.
 *  - 업무 설명: 결재 모듈은 원천 업무(휴가·서비스 신청 등)를 직접 알지 못한다. 문서의 resourceType/resourceId 를 담아 발행하면,
 *    해당 업무 모듈이 @EventListener 로 받아 자기 상태(예: 휴가 신청 APPROVED)를 같은 트랜잭션에서 동기화한다.
 *  - 책임      : 결재 → 업무 모듈 단방향 통지 계약 (모듈 간 직접 의존 방지)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.22  WCPS    최초작성 (결재 최종 승인 시 원천 신청 상태 동기화)
 * ============================================================================
 */
/**
 * @param aprvDocId    결재 문서 PK
 * @param resourceType 연결된 원천 업무 유형(예: LEAVE). 연결이 없으면 null
 * @param resourceId   연결된 원천 업무 식별자. 연결이 없으면 null
 * @param approved     true 최종 승인, false 반려
 * @param comment      마지막 결재자 의견(반려 사유 등, 없으면 빈 문자열)
 */
public record ApprovalCompletedEvent(Long aprvDocId, String resourceType, String resourceId, boolean approved, String comment) {

    /** 휴가 신청 결재 연결 유형 코드. */
    public static final String RESOURCE_LEAVE = "LEAVE";
}
