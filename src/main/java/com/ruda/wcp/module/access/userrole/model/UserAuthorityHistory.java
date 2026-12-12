package com.ruda.wcp.module.access.userrole.model;

import java.time.LocalDate;

import com.ruda.wcp.module.access.userrole.dto.request.AuthorityAction;

import lombok.Getter;
import lombok.Setter;

/**
 * 사용자 권한 변경 이력(tb_user_author_his) 저장 파라미터.
 *  - 저장 흐름의 '이력 저장' 단계에서 변경 1건마다 1행을 남긴다(append-only). 조회는 CamelHashMap.
 */
@Getter
@Setter
public class UserAuthorityHistory {

    private Long userId;
    private Long sysId;
    private Long authorGrpId;
    private Long userAuthorId;
    /** 변경 유형(GRANT/UPDATE_PERIOD/REVOKE) */
    private String actionCode;
    private LocalDate validFrom;
    private LocalDate validTo;
    private LocalDate prevValidFrom;
    private LocalDate prevValidTo;
    private String changeReason;
    private String createdBy;

    /** 변경 1건을 이력 모델로 만든다 (변경 전 기간은 UPDATE_PERIOD·REVOKE 에서만 의미). */
    public static UserAuthorityHistory of(AuthorityAction action, Long userId, Long sysId, Long authorGrpId,
            Long userAuthorId, LocalDate validFrom, LocalDate validTo, LocalDate prevValidFrom, LocalDate prevValidTo,
            String changeReason, String loginId) {
        UserAuthorityHistory history = new UserAuthorityHistory();
        history.actionCode = action.name();
        history.userId = userId;
        history.sysId = sysId;
        history.authorGrpId = authorGrpId;
        history.userAuthorId = userAuthorId;
        history.validFrom = validFrom;
        history.validTo = validTo;
        history.prevValidFrom = prevValidFrom;
        history.prevValidTo = prevValidTo;
        history.changeReason = changeReason;
        history.createdBy = loginId;
        return history;
    }
}
