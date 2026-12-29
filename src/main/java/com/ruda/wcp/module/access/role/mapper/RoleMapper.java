package com.ruda.wcp.module.access.role.mapper;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.access.role.dto.request.MenuPermissionSaveRequest.MenuPermissionItem;
import com.ruda.wcp.module.access.role.dto.request.RoleSearchRequest;
import com.ruda.wcp.module.access.role.model.AuthorGroup;

@Mapper
public interface RoleMapper {

    /**
     * 메소드명 : selectRoleList
     * 하는 일  : Role 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] RoleService 에서 호출
     * </pre>
     */
    List<AuthorGroup> selectRoleList(RoleSearchRequest condition);

    /**
     * 메소드명 : selectRole
     * 하는 일  : Role 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param authorGrpId SQL #{authorGrpId} 에 바인딩되는 값
     * @return 조회 결과(없으면 빈 Optional)
     * <pre>
     *  [사용처] RoleService 에서 호출
     * </pre>
     */
    Optional<AuthorGroup> selectRole(@Param("authorGrpId") Long authorGrpId);

    /**
     * 메소드명 : countRoleCode
     * 하는 일  : Role Code 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param authorGrpCode SQL #{authorGrpCode} 에 바인딩되는 값
     * @param excludeAuthorGrpId SQL #{excludeAuthorGrpId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] RoleService 에서 호출
     * </pre>
     */
    int countRoleCode(
            @Param("authorGrpCode") String authorGrpCode,
            @Param("excludeAuthorGrpId") Long excludeAuthorGrpId);

    int insertRole(AuthorGroup role);

    int updateRole(AuthorGroup role);

    int countRoleUsers(@Param("authorGrpId") Long authorGrpId);

    int countRoleProgramLinks(@Param("authorGrpId") Long authorGrpId);

    int countRoleGroupLinks(@Param("authorGrpId") Long authorGrpId);

    /** 사용 중인 권한그룹 선택 목록 (사용자 관리 화면). */
    List<CamelHashMap> selectActiveRoleOptions();

    int deleteRole(@Param("authorGrpId") Long authorGrpId);

    /** 메뉴 + 메뉴 권한 조인 결과 (조인 조회라 전용 모델 대신 CamelHashMap). */
    List<CamelHashMap> selectMenuPermissions(@Param("authorGrpId") Long authorGrpId);

    int countActiveMenus(@Param("menuIds") List<Long> menuIds);

    int updateDataScope(
            @Param("authorGrpId") Long authorGrpId,
            @Param("dataScopeCode") String dataScopeCode,
            @Param("updatedBy") String updatedBy);

    int deleteMenuPermissions(@Param("authorGrpId") Long authorGrpId);

    int deleteMenuPermissionsNotIn(
            @Param("authorGrpId") Long authorGrpId,
            @Param("menuIds") List<Long> menuIds);

    int upsertMenuPermissions(
            @Param("authorGrpId") Long authorGrpId,
            @Param("permissions") List<MenuPermissionItem> permissions,
            @Param("loginId") String loginId);
}
