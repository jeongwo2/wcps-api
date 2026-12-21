package com.ruda.wcp.module.system.organization.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** 관리자 조직 트리의 화면 계약. */
public record DepartmentAdminTreeResponse(
        @JsonProperty("dept_id") Long deptId,
        @JsonProperty("parent_dept_id") Long parentDeptId,
        @JsonProperty("dept_code") String deptCode,
        @JsonProperty("dept_nm") String deptNm,
        @JsonProperty("src_type_code") String srcTypeCode,
        @JsonProperty("use_yn") String useYn,
        @JsonProperty("member_cnt") int memberCnt,
        List<DepartmentAdminTreeResponse> children) {
    public static DepartmentAdminTreeResponse from(DepartmentTreeResponse source) {
        return new DepartmentAdminTreeResponse(source.deptId(), source.parentId(), source.deptCode(),
                source.deptNm(), source.sourceCode(), source.useYn(), source.primaryCount(),
                source.children().stream().map(DepartmentAdminTreeResponse::from).toList());
    }
}
