package com.ruda.wcp.module.devportal.doc.dto;

import java.util.List;

import org.apache.commons.lang3.StringUtils;

import com.ruda.wcp.global.api.PageCondition;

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

    private List<String> allowedTypes = List.of();

    /** 서버가 확인한 메뉴 권한을 목록 SQL에 전달한다. */
    public void restrictTo(List<String> types) {
        allowedTypes = List.copyOf(types);
    }

    public List<String> getAllowedTypes() {
        return allowedTypes;
    }

    /** 설계서의 q와 기존 keyword는 같은 검색 조건을 사용한다. */
    public void setQ(String query) {
        setKeyword(query);
    }

    /** 유형이 비어 있으면 null(전체). */
    public String getType() {
        return StringUtils.trimToNull(type);
    }

    /** SQL LIKE 패턴(소문자, %·_ 이스케이프). 검색어가 없으면 null. */
    public String getKeywordPattern() {
        return com.ruda.wcp.global.util.StringUtils.toLikePattern(keyword);
    }
}
