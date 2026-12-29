/* ============================================================================
 * 파일명: com.ruda.wcp.global.security.UserScopeResolver
 * 프로그램 목적: 로그인한 사용자의 UserScope(소속·권한) 를 만들어 준다.
 *  - 업무 설명: 요청 파라미터의 부서·사용자 ID 를 믿지 않고 항상 로그인 정보에서 계산한다(IDOR 방지).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 로그인 사용자 확인 2) 상위 부서 펼치기 3) 권한그룹 조회
 * 코딩 순서 : current()
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    최초작성
 * ============================================================================
 */
package com.ruda.wcp.global.security;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.ListUtils;

import lombok.RequiredArgsConstructor;

@Component // 게시판·공지·첨부 서비스가 함께 쓰는 Bean
@RequiredArgsConstructor
public class UserScopeResolver {

    private static final Long NO_ID = -1L; // [주의] 빈 목록은 SQL IN () 오류가 나므로 존재하지 않는 ID 를 넣는다

    private final UserScopeMapper mapper;
    private final UserIdResolver userIdResolver;
    private final CurrentUserProvider currentUserProvider;

    /**
     * 메소드명 : current
     * 하는 일  : 지금 로그인한 사용자의 소속·권한을 조회한다.
     * @return 판정 재료 (부서가 없으면 [-1])
     * <pre>
     *  [사용처] 게시판·공지 포털 서비스, 첨부 다운로드
     * </pre>
     */
    public UserScope current() {
        String loginId = currentUserProvider.getLoginId();
        Long userId = userIdResolver.requireUserId(loginId);
        List<Long> deptIds = mapper.selectDeptIds(userId);
        if (deptIds.isEmpty()) {
            deptIds = List.of(NO_ID);
        }
        List<Long> authorGrpIds = mapper.selectAuthorGrpIds(userId);
        if (authorGrpIds.isEmpty()) {
            authorGrpIds = List.of(NO_ID);
        }
        return new UserScope(userId, loginId, deptIds, withAncestors(deptIds), authorGrpIds);
    }

    /** 내 부서마다 최상위까지 거슬러 올라가며 ID 를 모은다. */
    private List<Long> withAncestors(List<Long> deptIds) {
        Map<Long, CamelHashMap> deptById = new HashMap<>();
        for (CamelHashMap dept : mapper.selectDeptTree()) {
            deptById.put(dept.getLong("deptId"), dept);
        }
        Set<Long> result = new LinkedHashSet<>();
        for (Long deptId : deptIds) {
            result.addAll(ListUtils.ancestorIds(deptById, deptId, dept -> dept.getLong("parentId")));
        }
        return List.copyOf(result);
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 로그인 → 소속·권한 계산. 데이터 흐름: 로그인 ID → userId → 부서·권한 조회 → UserScope.
 * - 개선점: TODO:[개선안] GEN_USER 를 전 임직원 기본 역할로 간주한다. 다른 기본 역할을 쓰면 XML 조건을 바꾼다.
 *
 * [초보자 핵심 개념]
 * 1) 트리 거슬러 올라가기 : 부모 ID 를 따라 반복하면 상위 조직이 모두 나온다.
 * 2) IDOR : 남의 ID 를 넣어 남의 자료를 보는 공격. 서버가 로그인 정보로만 판단하면 막힌다.
 * ============================================================================
 */
