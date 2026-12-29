package com.ruda.wcp.module.platform.approval.dto.request;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 결재 문서 임시저장·상신 요청(신규 등록 POST 와 임시저장 수정 PUT 이 같이 쓴다).
 * 결재선은 lines(유형 포함)를 우선하고, 없으면 line(결재자 ID 목록, 모두 APPR)을 쓴다.
 */
@Getter
@Setter
public class ApprovalSubmitRequest {
    @NotBlank
    @Pattern(regexp = "AUTH|WORK|ETC")
    private String type;

    @NotBlank
    @Size(max = 100)
    private String title;

    @NotBlank
    @Size(max = 2000)
    private String content;

    private boolean urgent;

    /** true 면 임시저장, false 면 상신. */
    private boolean draft;

    @Size(max = 50)
    private String resourceType;

    @Size(max = 100)
    private String resourceId;

    /** 결재 양식 코드(tb_aprv_form.form_code). 양식 없이 기안하면 null. */
    @Size(max = 30)
    private String formCode;
    private Long draftDeptId;
    /** 결재선에 그대로 적용한 내 결재선 ID(선택). 상신 시 사용 횟수를 올린다. 본인 소유가 아니면 무시된다. */
    private Long myLineId;
    private Long fileGrpId;
    private List<Long> fileIds = new ArrayList<>();

    /** 양식별 입력값(휴가: type·startDate·endDate·reason, 지출: amount·account 등). 서버가 JSON 으로 저장한다. */
    @Size(max = 30)
    private Map<String, Object> formData;

    /** 결재선(유형 포함). 순서대로 step_no 가 부여되고 참조(CC)는 항상 뒤로 보낸다. */
    @Valid
    @Size(max = 10)
    private List<Item> lines = new ArrayList<>();

    /** 결재자 ID 목록(구버전 호환, 모두 APPR). */
    @Size(max = 5)
    private List<Long> line = new ArrayList<>();

    /** 결재선 1행: 사용자, 유형(APPR 결재·AGREE 합의·REVIEW 검토·CC 참조), 전결 허용 여부. */
    public record Item(
            @NotNull Long userId,
            @NotBlank @Pattern(regexp = "APPR|AGREE|REVIEW|CC") String type,
            boolean delegate) {
    }
}
