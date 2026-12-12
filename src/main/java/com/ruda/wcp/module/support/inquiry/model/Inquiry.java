package com.ruda.wcp.module.support.inquiry.model;

import java.time.LocalDateTime;
import com.ruda.wcp.global.model.BaseAuditModel;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.support.inquiry.model.Inquiry
 * 프로그램 목적: 문의 단일 테이블 저장·조회 모델. API 요청에 직접 바인딩하지 않는다.
 * 주요 기능: 소유자·본문·상태·답변·감사 보관 / 코딩 순서: DTO → Service → Mapper
 * 변경이력: 2026.11.19 WCPS 최초작성
 * ============================================================================
 */
@Getter
@Setter
public class Inquiry extends BaseAuditModel {
    private Long inquiryId;
    private Long requesterId;
    private String typeCode;
    private String title;
    private String body;
    private String relatedScreenCode;
    private String statusCode;
    private String answerBody;
    private LocalDateTime answeredAt;
    private String answeredBy;
}

/* [코드 리뷰] 사용자 응답은 별도 DTO로 제한한다.
 * [초보자 핵심 개념] 상속으로 감사 필드를 재사용한다. 모델과 요청 DTO를 분리해 과다 할당을 막는다. */
