package com.ruda.wcp.module.platform.approval.service;

import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.KoreanStringUtils;
import com.ruda.wcp.module.auth.mapper.AuthMapper;
import com.ruda.wcp.module.platform.approval.mapper.ApprovalMapper;
import com.ruda.wcp.global.security.CurrentUserProvider;
import com.ruda.wcp.global.security.UserIdResolver;
import com.ruda.wcp.global.audit.AccessAction;
import com.ruda.wcp.global.audit.LogRecorder;

import lombok.RequiredArgsConstructor;

/** 기안자가 결재선에 지정할 사용자 후보를 조회한다. */
@Service
@RequiredArgsConstructor
public class PortalApprovalDirectoryService {
    private final ApprovalMapper approvalMapper;
    private final AuthMapper authMapper;
    private final CurrentUserProvider currentUserProvider;
    private final UserIdResolver userIdResolver;
    private final LogRecorder logRecorder;

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Candidate(Long userId, String userNm, Long deptId, String deptNm, String positionNm) {
        public static Candidate from(CamelHashMap row) {
            return new Candidate(row.getLong("userId"), row.getString("userNm"), row.getLong("deptId"),
                    row.getString("deptNm"), row.getString("positionNm"));
        }
    }

    @Transactional
    public PageResponse<Candidate> search(String keyword, Long deptId, int page, int size, String clientIp) {
        String search = StringUtils.trimToNull(keyword);
        if ((search != null && search.length() > 100) || (deptId != null && deptId <= 0)
                || page < 1 || page > PageCondition.MAX_PAGE || size < 1 || size > PageCondition.MAX_SIZE) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        String loginId = currentUserProvider.getLoginId();
        boolean allowed = authMapper.selectAccessibleMenus(loginId).stream()
                .anyMatch(menu -> Set.of("APR_REQ_SUB", "APR_LINE_MGT").contains(menu.getString("menuCode", "")));
        if (!allowed) throw new BusinessException(CommonErrorCode.FORBIDDEN);
        Long userId = userIdResolver.requireUserId(loginId);
        PageCondition paging = new PageCondition();
        paging.setPage(page);
        paging.setSize(size);
        PageResponse<Candidate> result;
        if (search != null && search.matches("[ㄱ-ㅎ]{2,}")) {
            // 같은 재직자·소속 조건으로 조회하고 이름 초성에 일치하는 결과만 페이지로 반환한다.
            var matches = approvalMapper.selectPortalDirectory(userId, null, deptId, null, 0).stream()
                    .filter(row -> KoreanStringUtils.getChosung(row.getString("userNm", "")).contains(search))
                    .toList();
            result = PageResponse.of(matches.stream().skip(paging.getOffset()).limit(size)
                    .map(Candidate::from).toList(), matches.size(), paging);
        } else {
            long total = approvalMapper.countPortalDirectory(userId, search, deptId);
            result = PageResponse.ofLoaded(total, paging,
                    () -> approvalMapper.selectPortalDirectory(userId, search, deptId, size, paging.getOffset())
                            .stream().map(Candidate::from).toList());
        }
        logRecorder.recordPersonalDataAccess(loginId, "USER", LogRecorder.TARGET_LIST,
                AccessAction.VIEW.code(), "결재자 후보 검색", clientIp);
        return result;
    }
}
