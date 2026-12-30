package com.ruda.wcp.module.access.usergroup.service;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.ListUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.access.usergroup.UserGroupErrorCode;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests.RoleLink;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests.RoleRemove;
import com.ruda.wcp.module.access.usergroup.mapper.UserGroupAdminMapper;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.service.UserGroupRoleLinkService
 * 프로그램 목적: 사용자 그룹에 연결된 역할(권한 그룹) 변경
 *  - 업무 설명: 추가·범위 수정·해제를 처리한다. 시스템 관리자(SYS) 역할은 연결할 수 없고, 오늘 시작분은 흔적 없이 삭제하며 이전 시작분은 어제로 종료한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 역할 연결 변경  2) 그룹 복사 시 역할 복사
 * 코딩 순서 : ① 변경 반영 ② 연결 가능 검사 ③ 연결 INSERT
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * 2026.12.14  WCPS    최초작성
 * 2026.12.22  WCPS    UserGroupAdminService(590줄)를 책임별로 분리 — 동작·API 변경 없음
 * ============================================================================
 */
@Service // 업무 서비스
@RequiredArgsConstructor // final 필드 생성자 주입
public class UserGroupRoleLinkService {

    private static final String ROLE_TYPE_SYSTEM = "SYS";

    private final UserGroupAdminMapper adminMapper;

    // ------------------------------------------------------------------ 역할 연결

    /** 역할 변경 diff 적용. 반환값은 실제 변경 건수. */
    @Transactional // 저장 서비스의 트랜잭션에 참여
    public int applyRoleChanges(Long groupId, GroupAdminRequests.RoleChanges changes, LocalDate today, String actor) {
        if (changes == null) {
            return 0;
        }
        int count = 0;
        for (RoleLink add : ListUtils.emptyIfNull(changes.add())) {
            linkRole(groupId, add, today, actor);
            count++;
        }
        for (RoleLink update : ListUtils.emptyIfNull(changes.update())) {
            changeRoleScope(groupId, update, today, actor);
            count++;
        }
        for (RoleRemove remove : ListUtils.emptyIfNull(changes.remove())) {
            if (unlinkRole(groupId, remove, today, actor)) {
                count++;
            }
        }
        return count;
    }

    private void linkRole(Long groupId, RoleLink add, LocalDate today, String actor) {
        checkRoleLinkable(add.authorGrpId());
        if (adminMapper.selectActiveRoleLink(groupId, add.authorGrpId(), today).isPresent()) {
            throw new BusinessException(UserGroupErrorCode.AUTH_ALREADY_LINKED);
        }
        insertRole(groupId, add.authorGrpId(), add.dataScopeCode(), today, actor);
    }

    private void changeRoleScope(Long groupId, RoleLink update, LocalDate today, String actor) {
        CamelHashMap link = adminMapper.selectActiveRoleLink(groupId, update.authorGrpId(), today)
                .orElseThrow(() -> new BusinessException(UserGroupErrorCode.AUTH_GROUP_NOT_AVAILABLE));
        adminMapper.updateRoleScope(link.getLong("userGroupAuthId"), update.dataScopeCode(), actor);
    }

    /** 연결을 해제한다. 이미 해제된 연결이면 아무것도 하지 않고 false(멱등). */
    private boolean unlinkRole(Long groupId, RoleRemove remove, LocalDate today, String actor) {
        Optional<CamelHashMap> link = adminMapper.selectActiveRoleLink(groupId, remove.authorGrpId(), today);
        if (link.isEmpty()) {
            return false;
        }
        Long linkId = link.get().getLong("userGroupAuthId");
        LocalDate from = link.get().getLocalDate("validFrom");
        if (from != null && !from.isBefore(today)) {
            adminMapper.deleteRoleLink(linkId); // 오늘 시작분은 흔적 없이 삭제
        } else {
            adminMapper.closeRoleLink(linkId, today.minusDays(1), actor);
        }
        return true;
    }

    /**
     * 메소드명 : copyRoles
     * 하는 일  : 원본 그룹의 현재 유효한 역할 연결을 새 그룹에 오늘 시작으로 복사한다.
     * @param sourceId 원본 그룹 ID
     * @param newId    새 그룹 ID
     * @param today    기준일(시작일)
     * @param actor    처리자 로그인 ID
     * <pre>
     *  [사용처] UserGroupAdminService.copy
     * </pre>
     */
    @Transactional // 저장 서비스의 트랜잭션에 참여
    public void copyRoles(Long sourceId, Long newId, LocalDate today, String actor) {
        for (CamelHashMap role : adminMapper.selectRoles(sourceId, today)) {
            insertRole(newId, role.getLong("authorGrpId"), role.getString("dataScopeCode"), today, actor);
        }
    }

    private void checkRoleLinkable(Long authorGrpId) {
        CamelHashMap role = adminMapper.selectRoleInfo(authorGrpId)
                .orElseThrow(() -> new BusinessException(UserGroupErrorCode.AUTH_GROUP_NOT_AVAILABLE));
        if (!YesNo.Y.equals(role.getString("useYn"))) {
            throw new BusinessException(UserGroupErrorCode.AUTH_GROUP_NOT_AVAILABLE);
        }
        if (ROLE_TYPE_SYSTEM.equals(role.getString("roleTypeCode"))) {
            throw new BusinessException(UserGroupErrorCode.PROTECTED_ROLE); // 시스템 관리자 역할은 그룹 연결 금지
        }
    }

    private void insertRole(Long groupId, Long authorGrpId, String scope, LocalDate from, String actor) {
        adminMapper.insertRoleLink(new CamelHashMap().set("groupId", groupId).set("authorGrpId", authorGrpId)
                .set("dataScopeCode", scope).set("validFrom", from).set("validTo", null).set("actor", actor));
    }
}
