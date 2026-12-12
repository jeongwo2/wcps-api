package com.ruda.wcp.module.devportal.doc.dto;

import org.apache.commons.lang3.StringUtils;

import com.ruda.wcp.global.request.PageCondition;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 개발 문서 검색 조건. 유형(FUNC·IF·UI_KIT·GUIDE)과 검색어(코드·제목·요약·화면·API·테이블)를 받는다. */
@Getter
@Setter
public class DevDocSearchRequest extends PageCondition {

    @Pattern(regexp = "^$|FUNC|IF|UI_KIT|GUIDE")
    private String type;

    @Size(max = 50)
    private String keyword;

    /** 유형이 비어 있으면 null(전체). */
    public String getType() {
        return StringUtils.trimToNull(type);
    }

    /** SQL LIKE 패턴(소문자, %·_ 이스케이프). 검색어가 없으면 null. */
    public String getKeywordPattern() {
        return com.ruda.wcp.global.util.StringUtils.toLikePattern(keyword);
    }
}
