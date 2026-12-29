package com.ruda.wcp.module.devportal.standard.dto.request;

import com.ruda.wcp.global.util.StringUtils;

import com.ruda.wcp.global.api.PageCondition;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 데이터 표준 조회 조건(용어·단어·도메인·코드 공통). 페이지·크기는 PageCondition 에서 상속한다.
 * 검색어는 LIKE 패턴(소문자, %·_ 이스케이프)으로 바꿔 SQL 에 #{} 로 바인딩한다.
 */
@Getter
@Setter
public class StandardSearchRequest extends PageCondition {

    /** 검색어(최대 50자). 없으면 전체. */
    @Size(max = 50)
    private String keyword;

    public void setQ(String query) {
        setKeyword(query);
    }

    /** SQL LIKE 용 패턴. 검색어가 없으면 null. %, _, 백슬래시는 일반 문자로 취급하도록 이스케이프한다. */
    public String getKeywordPattern() {
        return StringUtils.toLikePattern(keyword);
    }
}
