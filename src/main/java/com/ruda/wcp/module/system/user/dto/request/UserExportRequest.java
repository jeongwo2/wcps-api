package com.ruda.wcp.module.system.user.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 사용자 엑셀 다운로드 요청. 검색 조건은 목록(UserSearchRequest)과 같고, page·size 는 사용하지 않는다.
 * 다운로드 사유는 개인정보 접근 이력(tb_indvdl_info_inq_his.inq_purpose_desc)에 기록한다.
 */
@Getter
@Setter
public class UserExportRequest extends UserSearchRequest {

    /** 다운로드 사유 (이력 컬럼 255자 - 접두어 길이를 뺀 200자) */
    @NotBlank
    @Size(max = 200)
    private String downloadReason;
}
