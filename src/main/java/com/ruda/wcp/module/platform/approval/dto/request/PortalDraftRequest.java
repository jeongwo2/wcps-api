package com.ruda.wcp.module.platform.approval.dto.request;

import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 포털 기안 화면의 임시저장·상신 공통 입력. 임시저장에는 빈 제목·본문을 허용한다. */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record PortalDraftRequest(Long docId, Long version, Long formId, Long draftDeptId,
        @Pattern(regexp = "NORMAL") String securityCode,
        @Pattern(regexp = "Y|N") String urgentYn,
        @Size(max = 100) String title, @Size(max = 2000) String body,
        @Size(max = 30) Map<String, Object> formData,
        @Valid @Size(max = 40) List<Line> lines,
        @Size(max = 30) List<Long> cc,
        Long fileGrpId, List<Long> fileIds,
        boolean force, boolean attachWarningAck) {
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Line(Long approverId, @Pattern(regexp = "APPR|AGREE|REVIEW|CC") String apprTypeCode) { }
}
