package com.ruda.wcp.module.access.role;

/**
 * 권한그룹(역할) 요청 검증용 정규식 상수. DTO 마다 같은 정규식을 복사하지 않고 이 상수를 사용한다.
 */
public final class RolePatterns {

    /** 역할 구분 허용값 (SYS: 시스템관리자, BIZ: 업무·직책) */
    public static final String ROLE_TYPE = "^(SYS|BIZ)$";

    private RolePatterns() {
    }
}
