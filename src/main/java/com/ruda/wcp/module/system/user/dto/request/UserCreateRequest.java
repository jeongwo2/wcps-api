package com.ruda.wcp.module.system.user.dto.request;

import com.ruda.wcp.module.system.user.model.User;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 사용자 등록 요청. 공통 항목은 UserBaseRequest, 등록에만 받는 로그인 ID 를 추가한다.
 * 비밀번호는 받지 않는다 (서버가 임시 비밀번호를 발급해 BCrypt 해시로 저장).
 */
@Getter
@Setter
public class UserCreateRequest extends UserBaseRequest {

    /** 로그인 ID 규칙: 영문·숫자로 시작, 영문·숫자·점·밑줄·하이픈 4~50자 (ID 중복 확인 API 와 공유) */
    public static final String LOGIN_ID_REGEXP = "^[A-Za-z0-9][A-Za-z0-9._-]{3,49}$";

    @NotBlank
    @Size(max = 50) // login_id 컬럼 길이
    @Pattern(regexp = LOGIN_ID_REGEXP)
    private String loginId;

    /** 등록용 DB 모델 (PK 는 DB 발급, 비밀번호 해시·감사 컬럼은 Service 에서 설정). */
    public User toModel() {
        User user = super.toModel(null);
        user.setLoginId(loginId);
        return user;
    }
}
