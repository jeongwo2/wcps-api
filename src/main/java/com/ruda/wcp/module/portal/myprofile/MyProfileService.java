package com.ruda.wcp.module.portal.myprofile;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.module.system.user.mapper.UserMapper;
import com.ruda.wcp.global.security.CurrentUserProvider;
import com.ruda.wcp.global.security.UserIdResolver;
import com.ruda.wcp.global.audit.AccessAction;
import com.ruda.wcp.global.audit.LogRecorder;

import lombok.RequiredArgsConstructor;

/** 본인 프로필 조회와 개인정보 접근 기록. */
@Service
@RequiredArgsConstructor
public class MyProfileService {
    private final UserMapper userMapper;
    private final UserIdResolver userIdResolver;
    private final CurrentUserProvider currentUserProvider;
    private final LogRecorder logRecorder;

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Hr(String empNo, String userNm, String rankNm, String dutyNm,
            Long mainDeptId, String mainDeptNm, String email, String authMethod) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Contact(String mobileNoMasked) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Account(String authMethod, LocalDateTime lastLoginAt) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Profile(Hr hr, Contact contact, Account account, LocalDateTime version) { }

    @Transactional
    public Profile getMyProfile(String clientIp) {
        Long userId = userIdResolver.requireUserId();
        CamelHashMap row = userMapper.selectMyProfile(userId)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.UNAUTHORIZED));
        logRecorder.recordPersonalDataAccess(currentUserProvider.getLoginId(), "USER", userId.toString(),
                AccessAction.VIEW.code(), "내 정보 조회", clientIp);
        String authMethod = row.getString("authTypeCode");
        return new Profile(
                new Hr(row.getString("empNo"), row.getString("userNm"), row.getString("rankNm"),
                        row.getString("dutyNm"), row.getLong("mainDeptId"), row.getString("mainDeptNm"),
                        row.getString("email"), authMethod),
                new Contact(MaskingUtils.maskPhone(row.getString("mobileNo"))),
                new Account(authMethod, row.getLocalDateTime("lastLoginAt")),
                row.getLocalDateTime("updatedAt"));
    }
}
