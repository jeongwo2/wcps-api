package com.ruda.wcp.module.platform.approval.event;

import java.util.Map;

/**
 * 결재 상신 직후(같은 트랜잭션) 원천 업무가 자기 데이터를 만들 수 있게 알리는 이벤트.
 * 원천 업무가 실패하면 예외가 전파되어 상신도 함께 롤백된다. 생성한 원천 업무 ID 는 {@link #linkResource(String)} 로 돌려준다.
 *
 * @param aprvDocId    결재 문서 PK
 * @param resourceType 연결 업무 유형(예: LEAVE). 없으면 null
 * @param formData     양식 입력값
 */
public record ApprovalSubmitEvent(Long aprvDocId, String resourceType, Map<String, Object> formData, ResourceLink link) {

    /** 리스너가 원천 업무 ID 를 담아 돌려주는 상자. */
    public static final class ResourceLink {
        private String resourceId;

        public String resourceId() {
            return resourceId;
        }
    }

    public static ApprovalSubmitEvent of(Long aprvDocId, String resourceType, Map<String, Object> formData) {
        return new ApprovalSubmitEvent(aprvDocId, resourceType, formData, new ResourceLink());
    }

    /** 원천 업무가 만든 식별자를 결재 문서에 연결하도록 알린다. */
    public void linkResource(String resourceId) {
        link.resourceId = resourceId;
    }
}
