package com.ruda.wcp.global.audit;

import java.time.LocalDate;

import org.springframework.stereotype.Component;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.security.CurrentUserProvider;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.audit.HistoryRecorder
 * 프로그램 목적: 업무 변경 이력(사용자 변경·조직 개편·부서 발령·기준정보 변경) 기록 공통 모듈
 *  - 업무 설명: 업무 Mapper 에 이력 INSERT 를 따로 만들지 않고 이 클래스를 사용한다. 호출한 업무 트랜잭션 안에서 INSERT 하므로 업무 변경이 롤백되면 이력도 함께 사라진다(변경과 이력의 일치 보장).
 *  - 사용처    : recordUser → UserService(등록·수정), UserLeaveService(휴직·퇴직 등 신청 승인) / recordDept → DepartmentService(부서 생성·개명·이동·폐지·삭제)
 *                recordTransfer → UserService(부서 변경 시 전보 발령) / recordMasterChange → CommonCodeService(공통코드 변경, 복원 근거)
 *  - 수행자    : CurrentUserProvider.findLoginId (미인증이면 NULL). 이력 조회 화면 API 는 module.operation.history.HistoryService(HistoryQueryMapper)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Component
@RequiredArgsConstructor
public class HistoryRecorder {

    public static final String ACTION_USER_REGISTER = "REGISTER";
    public static final String ACTION_USER_MODIFY = "MODIFY";
    public static final String ACTION_USER_LOCK = "LOCK";
    public static final String ACTION_USER_UNLOCK = "UNLOCK";
    public static final String ACTION_DEPT_CREATE = "CREATE";
    public static final String ACTION_DEPT_RENAME = "RENAME";
    public static final String ACTION_DEPT_MOVE = "MOVE";
    public static final String ACTION_DEPT_CLOSE = "CLOSE";
    public static final String TRANSFER_TRANSFER = "TRANSFER";
    public static final String TRANSFER_DONE = "DONE";
    public static final String TARGET_CODE = "CODE";
    /** 권한그룹(역할) 변경 이력의 대상 구분 (tb_master_change_his.target_code) */
    public static final String TARGET_ROLE = "ROLE";
    /** 메뉴권한 관리(AMM_MENU_AUTH) 역할 매트릭스 변경 이력의 target_code. */
    public static final String TARGET_ROLE_MATRIX = "ROLE_MATRIX";
    // [변경 2026.12.15] 게시판 관리(CSM_BRD_MGT) 이력 대상: 게시판 설정 / 게시물 조치 / 댓글 조치
    public static final String TARGET_BOARD = "BOARD";
    public static final String TARGET_BOARD_POST = "BOARD_POST";
    public static final String TARGET_BOARD_CMT = "BOARD_CMT";
    // [변경 2026.12.15] 공지사항 관리(CSM_NOTI_MGT) 이력 대상
    public static final String TARGET_NOTICE = "NOTICE";
    public static final String TARGET_BATCH_JOB = "BATCH_JOB";
    public static final String TARGET_BATCH_RUN = "BATCH_RUN";
    // [변경 2026.12.15] 알림 템플릿 관리(CSM_MSG_TPL) 이력 대상
    public static final String TARGET_NOTIF_TPL = "NOTIF_TPL";
    public static final String MASTER_CREATE = "CREATE";
    public static final String MASTER_UPDATE = "UPDATE";
    public static final String MASTER_DELETE = "DELETE";

    private final HistoryMapper historyMapper;
    private final CurrentUserProvider currentUserProvider;

    /**
     * 사용자 계정 변경 이력을 남긴다.
     * @param detail 변경 내용 요약 (개인정보 값은 넣지 않는다)
     */
    public void recordUser(Long userId, String actionCode, String detail, String connectIp) {
        historyMapper.insertUserHistory(withLoginId(new CamelHashMap())
                .set("userId", userId).set("actionCode", actionCode).set("detail", detail).set("connectIp", connectIp));
    }

    /** 조직 개편 이력을 남긴다 (부서 코드·부서명은 삭제 후에도 보이도록 스냅샷으로 저장). */
    public void recordDept(Long deptId, String deptCode, String deptNm, String actionCode, String beforeVal, String afterVal) {
        historyMapper.insertDeptHistory(withLoginId(new CamelHashMap())
                .set("deptId", deptId).set("deptCode", deptCode).set("deptNm", deptNm).set("actionCode", actionCode)
                .set("beforeVal", beforeVal).set("afterVal", afterVal).set("reason", null));
    }

    /** 사용자 부서 변경을 오늘 시행한 전보(완료) 발령으로 남긴다. */
    public void recordTransfer(Long userId, Long fromDeptId, Long toDeptId, String fromPos, String toPos) {
        historyMapper.insertUserTransfer(withLoginId(new CamelHashMap())
                .set("userId", userId).set("typeCode", TRANSFER_TRANSFER).set("effectiveDate", DateTimeUtils.today())
                .set("fromDeptId", fromDeptId).set("toDeptId", toDeptId).set("fromPos", fromPos).set("toPos", toPos)
                .set("statusCode", TRANSFER_DONE));
    }

    /**
     * 기준정보 변경 이력을 남긴다. 복원 대상이 되므로 변경 전·후 값은 복원에 필요한 항목을 JSON 문자열로 넣는다.
     * @param refId 대상 행 PK (복원 시 사용)
     */
    public void recordMasterChange(String targetCode, String targetKey, Long refId, String actionCode, String beforeVal, String afterVal) {
        historyMapper.insertMasterChange(withLoginId(new CamelHashMap())
                .set("targetCode", targetCode).set("targetKey", targetKey).set("refId", refId).set("actionCode", actionCode)
                .set("beforeVal", beforeVal).set("afterVal", afterVal));
    }

    /**
     * 기준정보 변경 이력(대상명·변경 사유 포함). 사유가 필요한 변경(예: 메뉴권한 매트릭스 저장)에서 사용한다.
     * @param targetNm 대상 표시명(NULL 허용)
     * @param changeReason 변경 사유(NULL 허용, 500자 이내)
     */
    public void recordMasterChange(String targetCode, String targetKey, String targetNm, Long refId, String actionCode,
            String beforeVal, String afterVal, String changeReason) {
        historyMapper.insertMasterChange(withLoginId(new CamelHashMap())
                .set("targetCode", targetCode).set("targetKey", targetKey).set("targetNm", targetNm).set("refId", refId)
                .set("actionCode", actionCode).set("beforeVal", beforeVal).set("afterVal", afterVal).set("changeReason", changeReason));
    }

    /** 수행자 로그인 ID 를 한 곳에서 채운다 (미인증이면 NULL). 4개 기록 메서드가 공통으로 사용. */
    private CamelHashMap withLoginId(CamelHashMap his) {
        return his.set("loginId", currentUserProvider.findLoginId().orElse(null));
    }

    /** 오늘 날짜 (테스트·확장용 접근자) */
    public LocalDate today() {
        return DateTimeUtils.today();
    }
}

/* ============================================================================
 * [코드 리뷰] 변경 이력 기록 공통 모듈. 데이터 흐름: 업무 Service(@Transactional) → HistoryRecorder → HistoryMapper → tb_*_his 계열.
 * - 업무 트랜잭션에 참여하므로 업무 변경이 롤백되면 이력도 롤백된다. (로그와 달리 이력은 변경과 항상 일치해야 한다)
 * - ACTION_* / TRANSFER_* / MASTER_* 상수는 tb_*_his 의 구분 코드 값과 같아야 한다.
 * - TODO:[개선안] today() 는 테스트용 접근자라 시계 주입(Clock) 방식으로 바꾸면 더 명확하다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 트랜잭션 전파 : 호출한 Service 의 트랜잭션에 같이 묶여 커밋·롤백된다. 이 클래스에는 @Transactional 이 필요 없다.
 * 2) 스냅샷 저장 : 부서명·코드값을 이력에 복사해 두면 원본이 삭제·변경돼도 당시 내용을 볼 수 있다.
 * ============================================================================
 */
