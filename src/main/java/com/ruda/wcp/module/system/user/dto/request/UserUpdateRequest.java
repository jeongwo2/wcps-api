package com.ruda.wcp.module.system.user.dto.request;

import java.time.LocalDateTime;

import com.ruda.wcp.module.system.user.model.User;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * 사용자 수정 요청. 로그인 ID(업무 키)는 바꾸지 않는다.
 * version = 상세 조회 응답의 version(updated_at). 저장 시점의 값과 다르면 다른 사용자가 먼저 수정한 것으로 보고 409(USR_003).
 */
@Getter
@Setter
public class UserUpdateRequest extends UserBaseRequest {

    /** 낙관적 잠금 버전값 (tb_user.updated_at, 밀리초) - 별도 version 컬럼은 사용하지 않는다 */
    @NotNull
    private LocalDateTime version;

    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 DTO 를 저장용 모델로 변환한다. PK·감사 컬럼은 요청에서 받지 않고 Service 가 채운다.
     * @param userId 입력값
     * @return 저장용 모델
     * <pre>
     *  [사용처] Service 의 등록·수정
     * </pre>
     */
    @Override // 부모의 protected 메서드를 Service 에서 호출할 수 있게 공개
    public User toModel(Long userId) {
        return super.toModel(userId);
    }
}
