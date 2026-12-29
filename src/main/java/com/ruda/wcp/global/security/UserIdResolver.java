package com.ruda.wcp.global.security;

import org.springframework.stereotype.Component;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;

import lombok.RequiredArgsConstructor;

/**
 * 파일명: com.ruda.wcp.global.security.UserIdResolver
 * 프로그램 목적: 로그인 사용자의 PK(tb_user.user_id) 조회 단일 창구. 업무 Service 마다 같은 조회·예외 처리를 반복하지 않도록 한 곳에 둔다.
 *  - 책임      : 로그인 ID → 사용자 PK (없거나 사용 중지면 401). 인증 판정은 CurrentUserProvider 가 맡는다.
 *  - 사용처    : 포털·내 업무·개발자 포털·결재·설문 등 본인 데이터를 다루는 Service
 * 변경이력: 2026.11.23 신규(업무별 requireUserId·findUserId 중복 통합)
 */
@Component // Service 에서 생성자 주입으로 사용
@RequiredArgsConstructor // final 필드 생성자 주입
public class UserIdResolver {
    private final UserIdMapper mapper;
    private final CurrentUserProvider currentUserProvider;

    /** 현재 로그인 사용자의 PK. 미인증·계정 없음이면 401. */
    public Long requireUserId() {
        return requireUserId(currentUserProvider.getLoginId());
    }

    /** 지정한 로그인 ID 의 PK. 계정이 없거나 사용 중지면 401. */
    public Long requireUserId(String loginId) {
        return mapper.selectUserIdByLoginId(loginId).orElseThrow(() -> new BusinessException(CommonErrorCode.UNAUTHORIZED));
    }
}
