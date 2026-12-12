package com.ruda.wcp.module.platform.approval.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;

/** 결재 양식 목록 응답(기안 화면의 양식 선택·전결 기준). */
public record ApprovalFormResponse(String code, String name, String type, String description, String template,
        String bizLinkType, Integer keepYears, String delegateRole) {

    public static ApprovalFormResponse from(CamelHashMap row) {
        return new ApprovalFormResponse(row.getString("formCode"), row.getString("formNm"), row.getString("aprvTypeCode"),
                row.getString("formDesc"), row.getString("formTmpl"), row.getString("bizLinkType"),
                row.get("keepYears") == null ? null : row.getInteger("keepYears"), row.getString("delegateRole"));
    }
}
