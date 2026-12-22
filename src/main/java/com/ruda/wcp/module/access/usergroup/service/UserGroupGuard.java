package com.ruda.wcp.module.access.usergroup.service;

import org.springframework.stereotype.Component;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.access.usergroup.UserGroupErrorCode;
import com.ruda.wcp.module.access.usergroup.mapper.UserGroupAdminMapper;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.service.UserGroupGuard
 * 프로그램 목적: 사용자 그룹 공통 선행 검사(존재 확인·행 잠금·버전 확인)
 *  - 업무 설명: 조회·저장·구성원 변경 서비스가 같은 검사를 쓰도록 한 곳에 둔다. 낙관적 잠금 version 이 다르면 VERSION_CONFLICT.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 존재 확인  2) 행 잠금 + 버전 확인
 * 코딩 순서 : ① 존재 확인 ② 잠금·버전
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * 2026.12.14  WCPS    최초작성
 * 2026.12.22  WCPS    UserGroupAdminService(590줄)를 책임별로 분리 — 동작·API 변경 없음
 * ============================================================================
 */
@Component // 공통 검사 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
public class UserGroupGuard {

    private final UserGroupAdminMapper adminMapper;

    // ------------------------------------------------------------------ 공통 검사

    public void requireExists(Long groupId) {
        if (adminMapper.selectDetail(groupId, DateTimeUtils.today()).isEmpty()) {
            throw new BusinessException(UserGroupErrorCode.GROUP_NOT_FOUND);
        }
    }

    public CamelHashMap lockAndCheckVersion(Long groupId, Integer version) {
        CamelHashMap group = adminMapper.selectGroupForUpdate(groupId)
                .orElseThrow(() -> new BusinessException(UserGroupErrorCode.GROUP_NOT_FOUND));
        if (version == null || version != group.getInt("version", 0)) {
            throw new BusinessException(UserGroupErrorCode.VERSION_CONFLICT);
        }
        return group;
    }
}
