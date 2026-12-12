package com.ruda.wcp.module.system.user.dto.request;

/**
 * 사용자 목록 정렬 기준 화이트리스트. UserMapper.xml 의 &lt;choose&gt; 와 이름을 맞춘다 (${} 금지).
 */
public enum UserSortType {
    /** 로그인 ID 오름차순 (기본) */
    LOGIN_ID,
    /** 사용자명 오름차순 */
    USER_NM,
    /** 부서명 오름차순 */
    DEPT_NM,
    /** 최근 로그인순 */
    LAST_LOGIN_AT,
    /** 최근 수정순 */
    UPDATED_AT
}
