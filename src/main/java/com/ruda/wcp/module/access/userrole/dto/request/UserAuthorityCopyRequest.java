package com.ruda.wcp.module.access.userrole.dto.request;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 부서원 권한 복사 요청. 원본 사용자(sourceUserId)의 선택한 권한(authorityIds)을 대상 사용자들(targetUserIds)에게 복사한다.
 *  - 사용처: 권한별 사원 (POST /api/access/user-authority-copies)
 *  - 중복(이미 가진 권한)은 건너뛰고, 복사 성공·중복·실패 건수를 돌려준다(검증·집계는 Service).
 */
@Getter
@Setter
public class UserAuthorityCopyRequest {

    /** 복사 원본 사용자 PK */
    @NotNull
    @Positive
    private Long sourceUserId;

    /** 복사 대상 사용자 PK 목록 */
    @NotEmpty
    @Size(max = 200)
    private List<@NotNull @Positive Long> targetUserIds;

    /** 복사할 원본 권한 매핑 PK 목록 (tb_user_author.user_author_id) */
    @NotEmpty
    @Size(max = 200)
    private List<@NotNull @Positive Long> authorityIds;
}
