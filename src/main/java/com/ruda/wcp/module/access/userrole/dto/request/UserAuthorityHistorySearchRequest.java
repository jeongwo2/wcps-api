package com.ruda.wcp.module.access.userrole.dto.request;

import java.time.LocalDate;

import com.ruda.wcp.global.api.PageCondition;

import lombok.Getter;
import lombok.Setter;

/**
 * 사용자 권한 변경 이력 검색 조건. 페이징(page, size)은 공통 PageCondition 을 상속한다.
 *  - 사용처: 권한별 사원 > 변경 이력 (GET /api/access/users/{userId}/authority-history)
 *  - fromDate ~ toDate 는 변경 처리 일시(created_at) 기준 (하루 단위, 기간 유효성은 Service 에서 확인).
 */
@Getter
@Setter
public class UserAuthorityHistorySearchRequest extends PageCondition {

    private LocalDate fromDate;

    private LocalDate toDate;

    private AuthorityAction actionCode;

    public enum AuthorityAction { GRANT, UPDATE_PERIOD, REVOKE, EXPIRE }
}
