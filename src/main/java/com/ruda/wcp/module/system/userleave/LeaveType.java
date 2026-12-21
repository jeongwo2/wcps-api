package com.ruda.wcp.module.system.userleave;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.userleave.LeaveType
 * 프로그램 목적: 휴직·복직·퇴사 신청 구분과, 구분별로 허용되는 사원 상태·승인 후 상태를 한 곳에 정의
 *  - 업무 설명: 사원 상태(tb_user.status_code)는 ACTIVE(재직) / ON_LEAVE(휴직) / RETIRED(퇴사) 로 전이한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.17  WCPS    최초작성
 * ============================================================================
 */
public enum LeaveType {

    LEAVE("휴직", Set.of(LeaveType.STATUS_ACTIVE), LeaveType.STATUS_ON_LEAVE, true),
    RETURN("복직", Set.of(LeaveType.STATUS_ON_LEAVE), LeaveType.STATUS_ACTIVE, false),
    RESIGN("퇴사", Set.of(LeaveType.STATUS_ACTIVE, LeaveType.STATUS_ON_LEAVE), LeaveType.STATUS_RETIRED, false);

    /** 사원 상태 코드 (tb_user.status_code). 로그인은 ACTIVE 만 허용된다. */
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_ON_LEAVE = "ON_LEAVE";
    public static final String STATUS_RETIRED = "RETIRED";

    private final String label;
    private final Set<String> allowedFromStatuses; // 신청·승인 시점에 사원이 가져야 하는 상태
    private final String resultStatus;             // 승인 후 사원 상태
    private final boolean periodRequired;          // 종료 예정일(기간) 필수 여부

    LeaveType(String label, Set<String> allowedFromStatuses, String resultStatus, boolean periodRequired) {
        this.label = label;
        this.allowedFromStatuses = allowedFromStatuses;
        this.resultStatus = resultStatus;
        this.periodRequired = periodRequired;
    }

    public String getLabel() {
        return label;
    }

    public String getResultStatus() {
        return resultStatus;
    }

    public boolean isPeriodRequired() {
        return periodRequired;
    }

    /** 이 신청 구분을 처리할 수 있는 사원 상태인지 확인한다. */
    public boolean allows(String userStatus) {
        return allowedFromStatuses.contains(userStatus);
    }

    /** 퇴사 승인 시 계정도 사용 중지해야 하는지 여부 */
    public boolean disablesAccount() {
        return this == RESIGN;
    }

    public static Optional<LeaveType> of(String code) {
        return Arrays.stream(values()).filter(type -> type.name().equals(code)).findFirst();
    }
}
