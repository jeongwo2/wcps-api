package com.ruda.wcp.module.platform.approval.model;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

/** 문서별 순차 결재선 테이블(tb_aprv_line) 매핑 모델. stepNo 순서대로 결재하고, decisionCode 가 비어 있으면 아직 결정 전이다. */
@Getter
@Setter
public class ApprovalLine {
    private Long aprvLineId;
    private Long aprvDocId;
    private Long approverId;
    private String approverName;
    private Integer stepNo;
    private String apprStatCode; // READY 예정 / WAIT 대기 / APPR 승인 / REJ 반려 / SKIP 전결생략 (ERD APPR_STAT_CD)
    private String apprTypeCode; // APPR 결재 / AGREE 합의 / REVIEW 검토 / CC 참조
    private String delegateYn; // 전결 허용(Y 이면 이 결재자가 승인할 때 남은 결재 단계를 생략)
    private String decisionCode;
    private String decisionComment;
    private LocalDateTime decidedAt;
    private String createdBy;
}
