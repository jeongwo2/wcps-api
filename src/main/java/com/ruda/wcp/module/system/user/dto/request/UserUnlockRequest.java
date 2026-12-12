package com.ruda.wcp.module.system.user.dto.request;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 계정 잠금 일괄 해제 요청. 사유는 개인정보 접근 이력에 기록한다. */
@Getter
@Setter
public class UserUnlockRequest {

    @NotEmpty
    @Size(max = 100) // 한 번에 처리할 최대 계정 수
    private List<@NotNull @Positive Long> userIds;

    /** 해제 사유 (이력 컬럼 255자 - 접두어 길이를 뺀 200자) */
    @NotBlank
    @Size(max = 200)
    private String reason;
}
