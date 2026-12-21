package com.ruda.wcp.module.platform.approval.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.platform.approval.model.ApprovalDocument;
import com.ruda.wcp.module.platform.approval.model.ApprovalLine;

/** 결재 화면이 목록과 상세에 공통으로 사용하는 응답. */
public record ApprovalResponse(
        Long id,
        String type,
        String title,
        String content,
        boolean urgent,
        String status,
        Long drafter,
        String drafterName,
        LocalDate createdAt,
        Long version,
        String formCode,
        Map<String, Object> formData,
        String docNo,
        Integer currStepNo,
        Integer totStepCnt,
        List<Line> line,
        Long draftDeptId,
        Long fileGrpId) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(ApprovalResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param document 입력값
     * @param lines 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static ApprovalResponse from(ApprovalDocument document, List<ApprovalLine> lines) {
        return new ApprovalResponse(
                document.getAprvDocId(), document.getAprvTypeCode(), document.getTitle(), document.getContent(),
                YesNo.Y.equals(document.getUrgentYn()), document.getStatusCode(), document.getDrafterId(),
                document.getDrafterName(), document.getCreatedAt().toLocalDate(), document.getVersion(),
                document.getFormCode(), parseFormData(document.getFormDataJson()), document.getDocNo(),
                document.getCurrStepNo(), document.getTotStepCnt(),
                lines.stream().map(Line::from).toList(), document.getDraftDeptId(), document.getFileGrpId());
    }

    private static Map<String, Object> parseFormData(String json) {
        return json == null || json.isBlank() ? null : JsonUtils.toMap(json);
    }

    /** 결재선 1행. type 은 APPR 결재·AGREE 합의·REVIEW 검토·CC 참조, status 는 READY·WAIT·APPR·REJ·SKIP. */
    public record Line(Long id, String name, String decision, String comment, LocalDateTime at, String type, String status, boolean delegate) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(ApprovalResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param line 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        private static Line from(ApprovalLine line) {
            return new Line(line.getApproverId(), line.getApproverName(), line.getDecisionCode(),
                    line.getDecisionComment(), line.getDecidedAt(), line.getApprTypeCode(), line.getApprStatCode(),
                    YesNo.Y.equals(line.getDelegateYn()));
        }
    }
}
