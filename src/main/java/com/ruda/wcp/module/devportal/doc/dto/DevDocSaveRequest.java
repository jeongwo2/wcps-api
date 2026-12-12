package com.ruda.wcp.module.devportal.doc.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 개발 문서 등록·수정(최고관리자) 입력. 수정에서는 type·code 를 바꾸지 않는다(무시). 작성자·사용 여부는 받지 않는다.
 * 본문은 일반 텍스트이며 화면은 textContent 로만 표시한다.
 */
public record DevDocSaveRequest(
        @NotNull @Pattern(regexp = "FUNC|IF|UI_KIT|GUIDE") String type,
        @NotBlank @Size(max = 50) @Pattern(regexp = "[A-Za-z0-9_\\-]+") String code,
        @NotBlank @Size(max = 200) String title,
        @Size(max = 500) String summary,
        @Size(max = 4000) String content,
        @Size(max = 50) String screenCode,
        @Size(max = 200) String apiPath,
        @Size(max = 300) String tableNames,
        @Size(max = 300) String sourcePath,
        @Min(0) @Max(9999) Integer sortOrder) {
}
