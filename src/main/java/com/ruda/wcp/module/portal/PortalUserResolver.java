package com.ruda.wcp.module.portal;

import org.springframework.stereotype.Component;

import com.ruda.wcp.global.security.CurrentUserProvider;
import com.ruda.wcp.global.security.UserIdResolver;

import lombok.RequiredArgsConstructor;

/**
 * 로그인 사용자의 PK 를 구하는 포털 공통 Bean. 포털 Service 마다 같은 조회를 반복하지 않도록 한 곳에 둔다.
 */
@Component // 포털 Service 가 생성자 주입으로 사용
@RequiredArgsConstructor // final 필드 생성자 주입
public class PortalUserResolver {

    private final CurrentUserProvider currentUserProvider;
    private final UserIdResolver userIdResolver;

    /** 로그인 ID 로 사용자 PK 를 반환한다. 계정이 없으면 401. */
    public Long requireUserId() {
        return userIdResolver.requireUserId();
    }

    /** 로그인 ID(감사 컬럼 created_by·updated_by 에 사용). */
    public String loginId() {
        return currentUserProvider.getLoginId();
    }
}
