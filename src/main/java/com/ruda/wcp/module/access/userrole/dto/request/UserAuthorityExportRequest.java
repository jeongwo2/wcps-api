package com.ruda.wcp.module.access.userrole.dto.request;

import java.util.List;

import com.ruda.wcp.global.validation.UpperSnakeCode;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 사용자 권한 엑셀 다운로드 요청. 검색 조건(부서·키워드·상태) 또는 선택 사용자(userIds)로 대상 사용자를 정한다.
 *  - 사용처: 권한별 사원 (POST /api/access/users/authorities/export)
 *  - userIds 가 있으면 그 사용자들만, 없으면 검색 조건에 해당하는 사용자들의 권한을 내려받는다.
 */
@Getter
@Setter
public class UserAuthorityExportRequest {

    /** 선택 사용자 PK 목록 (있으면 이 사용자들만 대상) */
    @Size(max = 1000)
    private List<@Positive Long> userIds;

    @Positive
    private Long deptId;

    /** 로그인 ID 또는 사용자명 (부분 일치) */
    @Size(max = 50)
    private String keyword;

    /** 계정 상태 코드 (공통코드 USER_STATUS) */
    @Size(max = 20)
    @UpperSnakeCode
    private String statusCode;
}
