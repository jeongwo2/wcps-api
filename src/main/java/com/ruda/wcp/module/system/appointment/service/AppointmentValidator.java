package com.ruda.wcp.module.system.appointment.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.system.appointment.AppointmentErrorCode;
import com.ruda.wcp.module.system.appointment.ApptType;
import com.ruda.wcp.module.system.appointment.dto.request.AppointmentBaseRequest;
import com.ruda.wcp.module.system.appointment.dto.response.AppointmentResponses;
import com.ruda.wcp.module.system.appointment.mapper.AppointmentMapper;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.appointment.service.AppointmentValidator
 * 프로그램 목적: 발령 유형별 업무 규칙 검증(사전 검증·등록·수정·적용 직전 재검증)과 변경 전/후 미리보기 생성
 *  - 업무 설명: 검증은 DB 를 바꾸지 않는다. 오류가 있으면 저장하지 못하고, 경고(부서장 공석)는 저장을 허용한다.
 *  - 책임      : 규칙 판단만 한다. 저장·반영은 AppointmentCommandService 가 한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) validate 유형별 규칙 검증  2) buildPreview 변경 전/후 미리보기
 * 코딩 순서 : ① 대상자 조회 → ② 재직 상태 규칙 → ③ 유형별 필수·중복 규칙 → ④ 등록 전용 규칙(소급·예약 중복) → ⑤ 경고 → ⑥ 미리보기
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.13  WCPS    최초작성
 * ============================================================================
 */
@Component // 업무 규칙 검증 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
public class AppointmentValidator {

    /** 소급 발령 허용 범위(일) [확인 필요: 설계서 30일 제안] */
    static final int BACKDATE_LIMIT_DAYS = 30;

    static final String POSITION_GROUP = "POSI_CODE";
    static final String DUTY_GROUP = "DUTY_CODE";

    private static final String EMP_ACTIVE = "ACTIVE";
    private static final String EMP_ON_LEAVE = "ON_LEAVE";
    private static final String EMP_RETIRED = "RETIRED";
    private static final String USE_NO = "N";

    private static final String FIELD_TYPE = "apptType";
    private static final String FIELD_DEPT = "afterDeptId";
    private static final String FIELD_POSITION = "afterPositionCode";
    private static final String FIELD_DUTY = "afterDutyCode";
    private static final String FIELD_APPLY_DATE = "applyDate";
    private static final String FIELD_CONC_END = "concEndDate";

    private static final String LABEL_ACTIVE = "재직";
    private static final String LABEL_ON_LEAVE = "휴직";
    private static final String LABEL_RETIRED = "퇴사";
    private static final String LABEL_NONE = "-";

    private final AppointmentMapper mapper;

    /** 검증 결과. errors 의 첫 항목이 저장 시 던질 예외가 된다. */
    public static final class Result {
        private final List<Failure> errors = new ArrayList<>();
        private final List<AppointmentResponses.Issue> warnings = new ArrayList<>();
        private CamelHashMap snapshot;
        private AppointmentResponses.Preview preview;

        public boolean isValid() {
            return errors.isEmpty();
        }

        public Failure firstError() {
            return errors.get(0);
        }

        public CamelHashMap snapshot() {
            return snapshot;
        }

        public List<AppointmentResponses.Issue> warnings() {
            return warnings;
        }

        public AppointmentResponses.Validation toResponse() {
            List<AppointmentResponses.Issue> errorIssues = errors.stream()
                    .map(e -> new AppointmentResponses.Issue(e.code().getCode(), e.field(), e.code().getMessage())).toList();
            return new AppointmentResponses.Validation(errorIssues, List.copyOf(warnings), preview);
        }

        void error(AppointmentErrorCode code, String field) {
            errors.add(new Failure(code, field));
        }
    }

    /** 오류 1건 (오류 코드 + 문제가 된 입력 항목) */
    public record Failure(AppointmentErrorCode code, String field) {
    }

    /**
     * 메소드명 : validate
     * 하는 일  : 발령 입력을 유형별 업무 규칙으로 검증하고 변경 전/후 미리보기를 만든다. DB 는 바꾸지 않는다.
     * @param request       검증할 발령 입력 (등록·수정 요청 또는 적용 직전 DB 값으로 만든 요청)
     * @param excludeApptId 수정·적용 시 자기 자신을 예약 중복에서 제외할 발령 PK (신규는 null)
     * @param registering   true 면 등록 전용 규칙(소급 제한·같은 날 예약 중복)도 검사한다. 적용 직전 재검증은 false.
     * @return 오류·경고·미리보기
     */
    public Result validate(AppointmentBaseRequest request, Long excludeApptId, boolean registering) {
        Result result = new Result();
        CamelHashMap user = mapper.selectUserSnapshot(request.getUserId()).orElse(null);
        if (user == null) { // [1] 대상자 없음 → 이후 규칙을 판단할 수 없으므로 즉시 종료
            result.error(AppointmentErrorCode.USER_NOT_FOUND, "userId");
            return result;
        }
        result.snapshot = user;
        if (USE_NO.equals(user.getString("accountUseYn")) || EMP_RETIRED.equals(user.getString("employeeStatus"))) {
            result.error(AppointmentErrorCode.USER_RETIRED, "userId");
            return result;
        }

        ApptType type = request.getApptType();
        checkEmploymentRules(request, user, type, result);
        checkTypeRules(request, user, type, result);
        if (registering) {
            checkRegistrationRules(request, excludeApptId, result);
        }
        addWarnings(request, user, type, result);
        result.preview = buildPreview(request, user, type);
        return result;
    }

    /** [2] 재직 상태 규칙: 휴직 중이면 복직만, 휴직·복직은 직원 계정만, 휴직은 재직 중일 때만 */
    private void checkEmploymentRules(AppointmentBaseRequest request, CamelHashMap user, ApptType type, Result result) {
        String employeeStatus = user.getString("employeeStatus");
        if (EMP_ON_LEAVE.equals(employeeStatus) && type != ApptType.RETURN) {
            result.error(AppointmentErrorCode.TYPE_NOT_ALLOWED, FIELD_TYPE);
            return;
        }
        if ((type == ApptType.LEAVE || type == ApptType.RETURN) && user.getLong("employeeId") == null) {
            result.error(AppointmentErrorCode.EMPLOYEE_ONLY, FIELD_TYPE);
            return;
        }
        if (type == ApptType.RETURN && !EMP_ON_LEAVE.equals(employeeStatus)) {
            result.error(AppointmentErrorCode.TYPE_NOT_ALLOWED, FIELD_TYPE);
        }
        if (type == ApptType.LEAVE && !EMP_ACTIVE.equals(employeeStatus)) {
            result.error(AppointmentErrorCode.TYPE_NOT_ALLOWED, FIELD_TYPE);
        }
    }

    /** [3] 유형별 필수 항목·코드 유효성·변경 여부·겸직 규칙 */
    private void checkTypeRules(AppointmentBaseRequest request, CamelHashMap user, ApptType type, Result result) {
        LocalDate applyDate = request.getApplyDate();
        Long currentDeptId = user.getLong("deptId");
        requireFieldsByType(request, type, result);

        if (request.getAfterDeptId() != null
                && mapper.countActiveDept(request.getAfterDeptId(), applyDate) == 0) {
            result.error(AppointmentErrorCode.DEPT_NOT_AVAILABLE, FIELD_DEPT);
        }
        if (isUnavailableCode(POSITION_GROUP, request.getAfterPositionCode())) {
            result.error(AppointmentErrorCode.CODE_NOT_AVAILABLE, FIELD_POSITION);
        }
        if (isUnavailableCode(DUTY_GROUP, request.getAfterDutyCode())) {
            result.error(AppointmentErrorCode.CODE_NOT_AVAILABLE, FIELD_DUTY);
        }
        if (type == ApptType.TRANSFER && isNoChange(request, user)) {
            result.error(AppointmentErrorCode.NO_CHANGE, FIELD_DEPT);
        }
        if (type == ApptType.PROMOTE && Objects.equals(request.getAfterPositionCode(), user.getString("positionCode"))) {
            result.error(AppointmentErrorCode.NO_CHANGE, FIELD_POSITION);
        }
        if (type == ApptType.DUTY && Objects.equals(request.getAfterDutyCode(), user.getString("dutyCode"))) {
            result.error(AppointmentErrorCode.NO_CHANGE, FIELD_DUTY);
        }
        if (type == ApptType.CONC) {
            checkConcurrent(request, currentDeptId, result);
        }
        if (type == ApptType.CONC_END && request.getAfterDeptId() != null
                && mapper.selectActiveConc(request.getUserId(), request.getAfterDeptId(), applyDate).isEmpty()) {
            result.error(AppointmentErrorCode.CONC_NOT_FOUND, FIELD_DEPT);
        }
    }

    /** 유형별 필수 입력: 이동·입사=부서, 승진=직급, 직책 임면=직책, 겸직=부서·직책·종료예정일, 겸직해제=겸직 부서 */
    private void requireFieldsByType(AppointmentBaseRequest request, ApptType type, Result result) {
        if (type.changesMainDept() && request.getAfterDeptId() == null) {
            result.error(AppointmentErrorCode.FIELD_REQUIRED, FIELD_DEPT);
        }
        if (type == ApptType.PROMOTE && StringUtils.isBlank(request.getAfterPositionCode())) {
            result.error(AppointmentErrorCode.FIELD_REQUIRED, FIELD_POSITION);
        }
        if (type == ApptType.DUTY && StringUtils.isBlank(request.getAfterDutyCode())) {
            result.error(AppointmentErrorCode.FIELD_REQUIRED, FIELD_DUTY);
        }
        if (type.isConcurrent() && request.getAfterDeptId() == null) {
            result.error(AppointmentErrorCode.FIELD_REQUIRED, FIELD_DEPT);
        }
        if (type == ApptType.CONC && StringUtils.isBlank(request.getAfterDutyCode())) {
            result.error(AppointmentErrorCode.FIELD_REQUIRED, FIELD_DUTY);
        }
        if (type == ApptType.CONC && request.getConcEndDate() == null) { // [확인 필요] 무기한 겸직 허용 여부
            result.error(AppointmentErrorCode.FIELD_REQUIRED, FIELD_CONC_END);
        }
    }

    /** 겸직 규칙: 원소속과 다른 부서, 종료예정일은 적용일 이후, 같은 부서 기간 중복 불가 */
    private void checkConcurrent(AppointmentBaseRequest request, Long currentDeptId, Result result) {
        Long deptId = request.getAfterDeptId();
        if (deptId == null) {
            return;
        }
        if (deptId.equals(currentDeptId)) {
            result.error(AppointmentErrorCode.SAME_AS_MAIN_DEPT, FIELD_DEPT);
        }
        LocalDate endDate = request.getConcEndDate();
        if (endDate != null && endDate.isBefore(request.getApplyDate())) {
            result.error(AppointmentErrorCode.CONC_END_INVALID, FIELD_CONC_END);
            return;
        }
        if (mapper.countConcOverlap(request.getUserId(), deptId, request.getApplyDate(), endDate) > 0) {
            result.error(AppointmentErrorCode.CONC_OVERLAP, FIELD_APPLY_DATE);
        }
    }

    /** [4] 등록 전용 규칙: 소급 한도, 같은 날 예약 중복 */
    private void checkRegistrationRules(AppointmentBaseRequest request, Long excludeApptId, Result result) {
        LocalDate today = DateTimeUtils.today();
        if (request.getApplyDate().isBefore(today.minusDays(BACKDATE_LIMIT_DAYS))) {
            result.error(AppointmentErrorCode.BACKDATE_LIMIT, FIELD_APPLY_DATE);
        }
        if (mapper.countReservedSameDay(request.getUserId(), request.getApplyDate(), excludeApptId) > 0) {
            result.error(AppointmentErrorCode.RESERVED_DUPLICATE, FIELD_APPLY_DATE);
        }
    }

    /** [5] 경고: 부서장이 원부서를 떠나면 공석이 된다(자동 변경하지 않고 알리기만 한다) */
    private void addWarnings(AppointmentBaseRequest request, CamelHashMap user, ApptType type, Result result) {
        Long currentDeptId = user.getLong("deptId");
        boolean leavesDept = (type == ApptType.TRANSFER && !Objects.equals(request.getAfterDeptId(), currentDeptId))
                || type == ApptType.RESIGN;
        if (!leavesDept || currentDeptId == null) {
            return;
        }
        if (mapper.countHeadManager(request.getUserId(), currentDeptId, request.getApplyDate()) > 0) {
            result.warnings.add(new AppointmentResponses.Issue(AppointmentErrorCode.WARN_MANAGER_VACANT.getCode(), FIELD_TYPE,
                    user.getString("deptNm") + " " + AppointmentErrorCode.WARN_MANAGER_VACANT.getMessage()));
        }
    }

    private boolean isUnavailableCode(String group, String codeVal) {
        return StringUtils.isNotBlank(codeVal) && mapper.countCode(group, codeVal) == 0;
    }

    /** 이동 발령이 부서·직급·직책 모두 현재와 같으면 변경 없음 */
    private boolean isNoChange(AppointmentBaseRequest request, CamelHashMap user) {
        return Objects.equals(request.getAfterDeptId(), user.getLong("deptId"))
                && (request.getAfterPositionCode() == null || request.getAfterPositionCode().equals(user.getString("positionCode")))
                && (request.getAfterDutyCode() == null || request.getAfterDutyCode().equals(user.getString("dutyCode")));
    }

    /** [6] 변경 전 → 변경 후 미리보기 (이름은 공통코드·부서에서 조회, 미등록 코드는 코드값 그대로) */
    private AppointmentResponses.Preview buildPreview(AppointmentBaseRequest request, CamelHashMap user, ApptType type) {
        String employeeStatus = user.getString("employeeStatus");
        AppointmentResponses.PreviewSide before = new AppointmentResponses.PreviewSide(user.getString("deptNm"),
                user.getString("positionNm"), user.getString("dutyNm"), employmentLabel(employeeStatus));

        String deptNm = before.deptNm();
        if (request.getAfterDeptId() != null) {
            String afterDeptNm = mapper.selectDeptNm(request.getAfterDeptId()).orElse(null);
            if (type.changesMainDept()) {
                deptNm = afterDeptNm;
            } else if (type == ApptType.CONC) {
                deptNm = deptNm + " + (겸)" + afterDeptNm;
            } else if (type == ApptType.CONC_END) {
                deptNm = deptNm + " - (겸)" + afterDeptNm;
            }
        }
        boolean changesPosition = type.changesMainDept() || type == ApptType.PROMOTE;
        boolean changesDuty = type.changesMainDept() || type == ApptType.DUTY;
        String positionNm = changesPosition && StringUtils.isNotBlank(request.getAfterPositionCode())
                ? codeName(POSITION_GROUP, request.getAfterPositionCode()) : before.positionNm();
        String dutyNm = changesDuty && StringUtils.isNotBlank(request.getAfterDutyCode())
                ? codeName(DUTY_GROUP, request.getAfterDutyCode()) : before.dutyNm();
        String afterStatus = switch (type) {
            case LEAVE -> LABEL_ON_LEAVE;
            case RETURN -> LABEL_ACTIVE;
            case RESIGN -> LABEL_RETIRED;
            default -> before.employmentStatus();
        };
        return new AppointmentResponses.Preview(before, new AppointmentResponses.PreviewSide(deptNm, positionNm, dutyNm, afterStatus));
    }

    private String codeName(String group, String codeVal) {
        return mapper.selectCodeNames(group).stream()
                .filter(row -> codeVal.equals(row.getString("codeVal")))
                .map(row -> row.getString("codeNm"))
                .findFirst().orElse(codeVal);
    }

    private String employmentLabel(String employeeStatus) {
        if (EMP_ACTIVE.equals(employeeStatus)) {
            return LABEL_ACTIVE;
        }
        if (EMP_ON_LEAVE.equals(employeeStatus)) {
            return LABEL_ON_LEAVE;
        }
        return employeeStatus == null ? LABEL_NONE : LABEL_RETIRED;
    }
}
