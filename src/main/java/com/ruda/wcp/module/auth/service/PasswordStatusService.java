package com.ruda.wcp.module.auth.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.auth.mapper.AuthMapper;
import com.ruda.wcp.global.security.CurrentUserProvider;

import lombok.RequiredArgsConstructor;

/** 현재 로그인 계정의 비밀번호 상태 조회. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PasswordStatusService {
    private final AuthMapper mapper;
    private final CurrentUserProvider currentUserProvider;

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PasswordStatus(String authMethod, String loginId, LocalDateTime pwdChangedAt,
            String coverage) { }

    public PasswordStatus getStatus() {
        CamelHashMap row = mapper.selectPasswordStatus(currentUserProvider.getLoginId())
                .orElseThrow(() -> new BusinessException(CommonErrorCode.UNAUTHORIZED));
        String authMethod = row.getString("authMethod");
        return new PasswordStatus(authMethod, row.getString("loginId"),
                "SSO".equals(authMethod) ? null : row.getLocalDateTime("passwordChgAt"), "BASE_ONLY");
    }
}
