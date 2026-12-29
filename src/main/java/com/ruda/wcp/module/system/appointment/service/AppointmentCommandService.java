package com.ruda.wcp.module.system.appointment.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.system.appointment.AppointmentErrorCode;
import com.ruda.wcp.module.system.appointment.ApptStatus;
import com.ruda.wcp.module.system.appointment.ApptType;
import com.ruda.wcp.module.system.appointment.dto.request.AppointmentBaseRequest;
import com.ruda.wcp.module.system.appointment.dto.request.AppointmentCreateRequest;
import com.ruda.wcp.module.system.appointment.dto.request.AppointmentUpdateRequest;
import com.ruda.wcp.module.system.appointment.dto.response.AppointmentResponses;
import com.ruda.wcp.module.system.appointment.mapper.AppointmentMapper;
import com.ruda.wcp.module.system.appointment.model.Appointment;
import com.ruda.wcp.global.audit.HistoryRecorder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.appointment.service.AppointmentCommandService
 * 프로그램 목적: 발령 1건 단위의 쓰기 처리(등록·수정·취소·적용·실패 기록). 메서드마다 독립 트랜잭션이다.
 *  - 업무 설명: 일괄 처리·배치에서 한 건이 실패해도 다른 건이 계속되도록 건별 트랜잭션으로 나눈다.
 *               AppointmentService 가 별도 Bean 으로 호출하므로 자기 호출로 트랜잭션이 무시되지 않는다.
 *  - 책임      : 상태 전이(적용대기 → 적용완료/취소/실패), 소속·재직·겸직·권한 반영, 이력 기록.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) register 등록  2) update 수정  3) cancelOne 취소  4) applyOne 적용  5) markFailed 실패 기록
 * 코딩 순서 : ① 대상 발령 잠금 → ② 상태 확인 → ③ 업무 규칙 재검증 → ④ 유형별 반영 → ⑤ 상태·이력 기록
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.13  WCPS    최초작성
 * ============================================================================
 */
@Slf4j
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional // 기본 쓰기 트랜잭션 (메서드 호출마다 독립 실행되도록 Propagation 지정)
public class AppointmentCommandService {

    static final String SYSTEM_ACTOR = "SYSTEM";

    private static final String NO_PREFIX = "A";
    private static final String NO_SEPARATOR = "-";
    private static final int NO_SEQ_WIDTH = 4;
    private static final String SRC_LOCAL = "LOCAL";
    private static final String SRC_HR = "HR";
    private static final String EMP_ACTIVE = "ACTIVE";
    private static final String EMP_ON_LEAVE = "ON_LEAVE";
    private static final String EMP_RETIRED = "RETIRED";
    private static final String REVOKE_REASON = "퇴사 발령에 따른 권한 회수";
    private static final String HISTORY_MODIFY = "MODIFY";

    private final AppointmentMapper mapper;
    private final AppointmentValidator validator;
    private final HistoryRecorder historyRecorder;

    /**
     * 메소드명 : register
     * 하는 일  : [3 단계] 발령을 검증하고 적용대기 상태로 등록한다(발령번호 채번 포함). 적용은 호출자가 이어서 한다.
     * @param request 등록 요청 / actor 처리자 로그인 ID
     * @return 발령 PK·번호·상태 + 적용일
     * @throws BusinessException 검증 오류(APT_xxx)
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AppointmentResponses.Created register(AppointmentCreateRequest request, String actor) {
        // 같은 대상자의 등록과 적용을 직렬화해 앞선 요청이 저장한 발령까지 검증한다.
        lockTargetUser(request.getUserId());
        AppointmentValidator.Result check = validator.validate(request, null, true);
        throwIfInvalid(check);

        Appointment model = request.toModel();
        model.setApptNo(nextApptNo(request.getApplyDate()));
        model.setTransferStatusCode(ApptStatus.RESERVED.getDbCode());
        model.setSrcTypeCode(SRC_LOCAL);
        model.setAfterUserStatus(afterUserStatus(request.getApptType()));
        model.markCreatedBy(actor);
        mapper.insertAppt(model);
        log.info("[인사발령] 등록: apptId={}, type={}, applyDate={}", model.getTransferId(), request.getApptType(),
                request.getApplyDate());
        return new AppointmentResponses.Created(model.getTransferId(), model.getApptNo(), ApptStatus.RESERVED);
    }

    /**
     * 메소드명 : update
     * 하는 일  : [3 단계] 적용대기·수기 발령을 수정한다(낙관적 잠금).
     * @throws BusinessException 없음(APT_001), 이미 처리(APT_011), HR 원천(APT_012), 동시 수정(APT_014), 검증 오류
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AppointmentResponses.Saved update(Long apptId, AppointmentUpdateRequest request, String actor) {
        CamelHashMap row = mapper.selectApptForUpdate(apptId)
                .orElseThrow(() -> new BusinessException(AppointmentErrorCode.NOT_FOUND));
        requireEditable(row);
        if (!request.getUserId().equals(row.getLong("userId"))) { // 대상자 변경은 허용하지 않는다(새 발령으로 등록)
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        lockTargetUser(request.getUserId());
        throwIfInvalid(validator.validate(request, apptId, true));

        Appointment model = request.toModel();
        model.setAfterUserStatus(afterUserStatus(request.getApptType()));
        if (mapper.updateAppt(apptId, request.getVersion(), model, actor) == 0) {
            throw new BusinessException(AppointmentErrorCode.VERSION_CONFLICT);
        }
        return new AppointmentResponses.Saved(apptId, request.getVersion() + 1);
    }

    /**
     * 메소드명 : cancelOne
     * 하는 일  : [2 단계] 적용대기 발령 1건을 취소한다. 반영된 발령은 취소하지 않고 정정 발령을 낸다.
     * @throws BusinessException 없음(APT_001), 이미 처리(APT_011), HR 원천(APT_012)
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void cancelOne(Long apptId, Integer version, String reason, String actor) {
        CamelHashMap row = mapper.selectApptForUpdate(apptId)
                .orElseThrow(() -> new BusinessException(AppointmentErrorCode.NOT_FOUND));
        requireEditable(row);
        requireVersion(row, version);
        if (mapper.updateCancel(apptId, reason, actor) == 0) {
            throw new BusinessException(AppointmentErrorCode.ALREADY_PROCESSED);
        }
        log.info("[인사발령] 취소: apptId={}", apptId);
    }

    /**
     * 메소드명 : applyOne
     * 하는 일  : [3 단계] 발령 1건을 소속·재직·겸직·권한에 반영하고 적용완료로 기록한다(한 트랜잭션, 실패 시 전부 롤백).
     *            적용일이 미래인 발령을 즉시적용하면 적용일을 오늘로 당긴다.
     * @param apptId       발령 PK
     * @param actor        처리자(배치는 SYSTEM)
     * @param moveToToday  true 면 미래 적용일을 오늘로 바꾼 뒤 적용(선택 즉시적용)
     * @param reason       처리 사유(이력에만 남김, 없으면 null)
     * @throws BusinessException 없음(APT_001), 이미 처리(APT_011), 재검증 오류(APT_xxx)
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void applyOne(Long apptId, Integer version, String actor, boolean moveToToday, String reason) {
        CamelHashMap row = mapper.selectApptForUpdate(apptId)
                .orElseThrow(() -> new BusinessException(AppointmentErrorCode.NOT_FOUND));
        ApptStatus status = ApptStatus.fromDbCode(row.getString("statusDbCode"));
        if (status != ApptStatus.RESERVED && status != ApptStatus.FAILED) { // 이미 적용·취소된 건은 건너뛴다
            throw new BusinessException(AppointmentErrorCode.ALREADY_PROCESSED);
        }
        requireVersion(row, version);
        Long userId = row.getLong("userId");
        lockTargetUser(userId);

        LocalDate today = DateTimeUtils.today();
        if (moveToToday && row.getLocalDate("applyDate").isAfter(today)) {
            mapper.updateEffectiveDate(apptId, today, actor);
            row.set("applyDate", today);
        }

        AppointmentCreateRequest input = toRequest(row);
        AppointmentValidator.Result check = validator.validate(input, apptId, false); // 적용 시점 기준 재검증
        throwIfInvalid(check);
        CamelHashMap user = check.snapshot();

        ApptType type = input.getApptType();
        Long concId = reflect(type, input, user, row, actor);
        mapper.updateApplied(apptId, user.getLong("deptId"), user.getString("positionCode"), user.getString("dutyCode"),
                user.getString("positionNm"), afterPositionName(type, input, user), concId, actor);
        historyRecorder.recordUser(userId, HISTORY_MODIFY,
                "인사발령 적용 " + row.getString("apptNo") + " " + type + (reason == null ? "" : " - " + reason), null);
        log.info("[인사발령] 적용: apptId={}, type={}, actor={}", apptId, type, actor);
    }

    /**
     * 메소드명 : markFailed
     * 하는 일  : [1 단계] 적용 실패를 별도 트랜잭션으로 기록한다(적용 트랜잭션은 이미 롤백된 상태).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(Long apptId, Integer version, String failReason, String actor) {
        mapper.updateFailed(apptId, version, failReason, actor);
    }

    /** 발령 행을 잠근 이후 조회 버전을 확인해 그 사이에 저장된 수정 내용을 보호한다. */
    private void requireVersion(CamelHashMap row, Integer version) {
        if (version != null && !Objects.equals(version, row.getInteger("version"))) {
            throw new BusinessException(AppointmentErrorCode.VERSION_CONFLICT);
        }
    }

    private void lockTargetUser(Long userId) {
        mapper.lockUser(userId).orElseThrow(() -> new BusinessException(AppointmentErrorCode.USER_NOT_FOUND));
    }

    /** 유형별 반영. 겸직 등록·해제는 반영된 겸직 ID 를 돌려주고 나머지는 null. */
    private Long reflect(ApptType type, AppointmentBaseRequest input, CamelHashMap user, CamelHashMap row, String actor) {
        Long userId = user.getLong("userId");
        Long employeeId = user.getLong("employeeId");
        switch (type) {
            case HIRE, TRANSFER -> assign(user, input.getAfterDeptId(), input.getAfterPositionCode(), input.getAfterDutyCode(), actor);
            case PROMOTE -> assign(user, null, input.getAfterPositionCode(), null, actor);
            case DUTY -> assign(user, null, null, input.getAfterDutyCode(), actor);
            case CONC -> {
                return openConcurrent(userId, input, actor);
            }
            case CONC_END -> {
                return closeConcurrent(userId, input, actor);
            }
            case LEAVE -> mapper.updateEmployeeStatus(employeeId, EMP_ON_LEAVE, actor);
            case RETURN -> mapper.updateEmployeeStatus(employeeId, EMP_ACTIVE, actor);
            case RESIGN -> resign(user, row.getString("apptNo"), actor);
            default -> throw new BusinessException(AppointmentErrorCode.APPLY_FAILED);
        }
        return null;
    }

    /** 직원 연결 사용자는 직원 테이블, 그 외는 사용자 테이블의 소속·직급·직책을 바꾼다(값이 없으면 유지). */
    private void assign(CamelHashMap user, Long deptId, String positionCode, String dutyCode, String actor) {
        Long employeeId = user.getLong("employeeId");
        if (employeeId != null) {
            mapper.updateEmployeeAssignment(employeeId, deptId, positionCode, dutyCode, actor);
            return;
        }
        mapper.updateUserAssignment(user.getLong("userId"), deptId, positionCode, dutyCode, actor);
    }

    private Long openConcurrent(Long userId, AppointmentBaseRequest input, String actor) {
        CamelHashMap conc = new CamelHashMap()
                .set("userId", userId).set("deptId", input.getAfterDeptId()).set("dutyCode", input.getAfterDutyCode())
                .set("startDate", input.getApplyDate()).set("endDate", input.getConcEndDate())
                .set("remark", null).set("actor", actor);
        mapper.insertConc(conc);
        return conc.getLong("concId");
    }

    private Long closeConcurrent(Long userId, AppointmentBaseRequest input, String actor) {
        CamelHashMap active = mapper.selectActiveConc(userId, input.getAfterDeptId(), input.getApplyDate())
                .orElseThrow(() -> new BusinessException(AppointmentErrorCode.CONC_NOT_FOUND));
        Long concId = active.getLong("concId");
        mapper.closeConc(concId, input.getApplyDate().minusDays(1), actor);
        return concId;
    }

    /** 퇴사: 직원 재직 상태 퇴직, 계정 사용 중지(세션 무효화), 권한 전체 회수와 회수 이력 */
    private void resign(CamelHashMap user, String apptNo, String actor) {
        Long userId = user.getLong("userId");
        Long employeeId = user.getLong("employeeId");
        if (employeeId != null) {
            mapper.updateEmployeeStatus(employeeId, EMP_RETIRED, actor);
        }
        mapper.disableUser(userId, actor);
        List<CamelHashMap> authorities = mapper.selectUserAuthorities(userId);
        for (CamelHashMap authority : authorities) {
            mapper.insertAuthorRevokeHistory(new CamelHashMap()
                    .set("userId", userId).set("sysId", authority.getLong("sysId")).set("authorGrpId", authority.getLong("authorGrpId"))
                    .set("userAuthorId", authority.getLong("userAuthorId")).set("validFrom", authority.getLocalDate("validFrom"))
                    .set("validTo", authority.getLocalDate("validTo")).set("reason", REVOKE_REASON + " " + apptNo)
                    .set("actor", actor));
        }
        mapper.deleteUserAuthorities(userId);
    }

    private String afterPositionName(ApptType type, AppointmentBaseRequest input, CamelHashMap user) {
        boolean changes = type.changesMainDept() || type == ApptType.PROMOTE;
        if (!changes || input.getAfterPositionCode() == null) {
            return user.getString("positionNm");
        }
        return mapper.selectCodeNames(AppointmentValidator.POSITION_GROUP).stream()
                .filter(code -> input.getAfterPositionCode().equals(code.getString("codeVal")))
                .map(code -> code.getString("codeNm")).findFirst().orElse(input.getAfterPositionCode());
    }

    /** 수정·취소 가능 여부: 적용대기이고 수기(LOCAL) 발령만 */
    private void requireEditable(CamelHashMap row) {
        if (SRC_HR.equals(row.getString("srcTypeCode"))) {
            throw new BusinessException(AppointmentErrorCode.HR_LOCKED);
        }
        if (ApptStatus.fromDbCode(row.getString("statusDbCode")) != ApptStatus.RESERVED) {
            throw new BusinessException(AppointmentErrorCode.ALREADY_PROCESSED);
        }
    }

    private void throwIfInvalid(AppointmentValidator.Result check) {
        if (!check.isValid()) {
            throw new BusinessException(check.firstError().code());
        }
    }

    /** 월별 발령번호: A + yyMM + - + 4자리 순번. 마지막 번호를 잠그고 1 증가시켜 동시 등록의 중복을 막는다. */
    private String nextApptNo(LocalDate applyDate) {
        String prefix = NO_PREFIX + DateTimeUtils.format(applyDate, "yyMM");
        int next = mapper.selectLatestApptNo(prefix)
                .map(last -> Integer.parseInt(last.substring(prefix.length() + NO_SEPARATOR.length())) + 1)
                .orElse(1);
        return prefix + NO_SEPARATOR + String.format("%0" + NO_SEQ_WIDTH + "d", next);
    }

    private String afterUserStatus(ApptType type) {
        return switch (type) {
            case LEAVE -> EMP_ON_LEAVE;
            case RETURN -> EMP_ACTIVE;
            case RESIGN -> EMP_RETIRED;
            default -> null;
        };
    }

    /** DB 발령 행 → 검증 입력. 적용 직전에 저장된 값 그대로 재검증하기 위한 변환이다. */
    private AppointmentCreateRequest toRequest(CamelHashMap row) {
        AppointmentCreateRequest request = new AppointmentCreateRequest();
        request.setUserId(row.getLong("userId"));
        request.setApptType(ApptType.valueOf(row.getString("apptType")));
        request.setApplyDate(row.getLocalDate("applyDate"));
        request.setAfterDeptId(row.getLong("afterDeptId"));
        request.setMainYn(row.getString("mainYn"));
        request.setAfterPositionCode(row.getString("afterPositionCode"));
        request.setAfterDutyCode(row.getString("afterDutyCode"));
        request.setConcEndDate(row.getLocalDate("concEndDate"));
        request.setReason(row.getString("reason"));
        return request;
    }
}
