package com.ruda.wcp.module.access.userrole.dto.request;

/**
 * 사용자 권한 일괄 저장의 변경 유형.
 *  - GRANT        : 새 권한그룹 부여 (sysId + authorGrpId 필요)
 *  - UPDATE_PERIOD: 기존 부여의 유효기간 변경 (userAuthorId + version 필요)
 *  - REVOKE       : 기존 부여 회수(삭제) (userAuthorId + version 필요)
 */
public enum AuthorityAction {
    GRANT,
    UPDATE_PERIOD,
    REVOKE
}
