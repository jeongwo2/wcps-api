package com.ruda.wcp.module.access.usergroup.service;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.service.UserGroupCodes
 * 프로그램 목적: 사용자 그룹 관리 서비스들이 함께 쓰는 이력 대상 코드와 이력 값 최대 길이
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * 2026.12.22  WCPS    UserGroupAdminService 분리에 따라 서비스별 중복 상수를 한 곳으로 모음
 * ============================================================================
 */
public final class UserGroupCodes {

    /** 변경 이력 대상 코드 */
    public static final String TARGET_CODE = "USER_GROUP";
    /** 변경 이력 값 최대 길이 */
    public static final int HISTORY_VALUE_MAX = 500;

    private UserGroupCodes() {
    }
}
