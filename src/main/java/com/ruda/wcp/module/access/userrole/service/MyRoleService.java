package com.ruda.wcp.module.access.userrole.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.access.userrole.mapper.UserAuthorityMapper;
import com.ruda.wcp.global.security.UserIdResolver;
import com.ruda.wcp.global.code.PlatformCodes;

import lombok.RequiredArgsConstructor;

/** 현재 스키마에 저장된 본인 직접 부여 권한만 조회한다. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MyRoleService {
    private final UserAuthorityMapper mapper;
    private final UserIdResolver userIdResolver;

    public record Role(Long authorGrpId, String authorGrpCode, String authorGrpNm, String dataScope,
            LocalDate validFrom, LocalDate validTo, Long daysLeft, String sourceType) { }

    public record MyRoles(LocalDate baseDate, String coverage, List<Role> list) { }

    public MyRoles getMyRoles(int includeExpiredDays) {
        if (includeExpiredDays != 0 && includeExpiredDays != 30) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        LocalDate today = DateTimeUtils.today();
        LocalDate earliest = today.minusDays(includeExpiredDays);
        List<Role> roles = mapper.selectUserAuthorities(userIdResolver.requireUserId(), null).stream()
                .filter(row -> PlatformCodes.SYS_CODE.equals(row.getString("sysCode")))
                .filter(row -> "Y".equals(row.getString("sysUseYn")) && "Y".equals(row.getString("authorGrpUseYn")))
                .filter(row -> row.getLocalDate("validFrom") == null || !row.getLocalDate("validFrom").isAfter(today))
                .filter(row -> row.getLocalDate("validTo") == null || !row.getLocalDate("validTo").isBefore(earliest))
                .map(row -> toRole(row, today)).toList();
        return new MyRoles(today, "DIRECT_ONLY", roles);
    }

    private Role toRole(CamelHashMap row, LocalDate today) {
        LocalDate validTo = row.getLocalDate("validTo");
        return new Role(row.getLong("authorGrpId"), row.getString("authorGrpCode"),
                row.getString("authorGrpNm"), row.getString("dataScopeCode"),
                row.getLocalDate("validFrom"), validTo,
                validTo == null ? null : ChronoUnit.DAYS.between(today, validTo), "DIRECT");
    }
}
