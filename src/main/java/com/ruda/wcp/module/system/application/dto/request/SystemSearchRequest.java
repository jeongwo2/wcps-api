package com.ruda.wcp.module.system.application.dto.request;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 시스템 목록 검색 조건. 페이징(page, size)은 공통 PageCondition 을 상속한다.
 *  - 예) /api/systems?keyword=WCP&amp;useYn=Y&amp;page=1&amp;size=20
 *  - 엑셀 다운로드도 같은 조건을 재사용해 목록과 결과가 일치하게 한다.
 */
@Getter // MyBatis XML 이 #{keyword} 등으로 읽음
@Setter // 쿼리 파라미터 → DTO 바인딩
public class SystemSearchRequest extends PageCondition {

    /** 시스템 코드 또는 시스템명 (부분 일치). 상한은 더 긴 sys_nm(100) 기준 */
    @Size(max = 100)
    private String keyword;

    @YesNo
    private String useYn;
}
