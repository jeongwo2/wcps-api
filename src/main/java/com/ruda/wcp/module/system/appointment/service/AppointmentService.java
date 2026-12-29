package com.ruda.wcp.module.system.appointment.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.excel.ExcelUtils;
import com.ruda.wcp.global.excel.ExcelUtils.ExcelColumn;
import com.ruda.wcp.module.system.appointment.AppointmentErrorCode;
import com.ruda.wcp.module.system.appointment.ApptStatus;
import com.ruda.wcp.module.system.appointment.dto.request.AppointmentBaseRequest;
import com.ruda.wcp.module.system.appointment.dto.request.AppointmentBulkRequest;
import com.ruda.wcp.module.system.appointment.dto.request.AppointmentCreateRequest;
import com.ruda.wcp.module.system.appointment.dto.request.AppointmentSearchRequest;
import com.ruda.wcp.module.system.appointment.dto.request.AppointmentUpdateRequest;
import com.ruda.wcp.module.system.appointment.dto.request.ConcurrentSearchRequest;
import com.ruda.wcp.module.system.appointment.dto.response.AppointmentResponses;
import com.ruda.wcp.module.system.appointment.mapper.AppointmentMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.AccessAction;
import com.ruda.wcp.global.audit.LogRecorder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.appointment.service.AppointmentService
 * 프로그램 목적: 인사발령 관리(UOM_APPT_MGT) 조회와 등록·일괄 처리 오케스트레이션
 *  - 업무 설명: 조회는 읽기 전용 트랜잭션, 등록·일괄 취소·일괄 적용은 트랜잭션 밖에서 건별로 AppointmentCommandService 를 호출한다.
 *               건별 독립 처리라 일부 실패해도 나머지는 계속되고, 결과는 건별로 돌려준다.
 *  - 보안      : 모든 기능에서 서버가 관리자 권한을 다시 확인한다. 엑셀은 사번·성명·부서만 담고 다운로드 이력을 남긴다.
 *  - 책임      : 권한 확인, 조회 조건 검증, 응답 조립, 건별 오류 수집
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 요약·목록·상세  2) 사전 검증  3) 등록(+즉시 적용)·수정  4) 일괄 취소·즉시적용  5) 겸직 현황·대상자 소속  6) 엑셀  7) 적용 배치 본문
 * 코딩 순서 : ① 관리자 확인 → ② 조건 검증 → ③ 조회/호출 → ④ 응답 변환
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.13  WCPS    최초작성
 * ============================================================================
 */
@Slf4j
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경은 CommandService 가 건별 트랜잭션으로 처리
public class AppointmentService {

    private static final int MAX_PERIOD_YEARS = 1;
    private static final int EXPORT_MAX_ROWS = 50_000; // [확인 필요] 엑셀 최대 건수
    private static final String EXPORT_FILE_PREFIX = "인사발령_";
    private static final String EXPORT_SHEET_NAME = "인사발령";
    private static final String LOG_TARGET_TYPE = "APPOINTMENT";
    private static final String RESULT_SUCCESS = "SUCCESS";
    private static final String RESULT_EXCLUDED = "EXCLUDED";
    private static final String RESULT_FAILED = "FAILED";
    private static final String REASON_NOT_FOUND = "발령을 찾을 수 없습니다.";
    private static final String REASON_CANCELED = "취소되었습니다.";
    private static final String REASON_APPLIED = "적용되었습니다.";
    private static final String REASON_UNEXPECTED = "처리 중 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.";
    private static final String SRC_HR = "HR";
    private static final String SUMMARY_NONE = "-";

    private final AppointmentMapper mapper;
    private final AppointmentCommandService commandService;
    private final AppointmentValidator validator;
    private final AdministratorChecker administratorChecker;
    private final LogRecorder logRecorder;

    // ------------------------------------------------------------------ [1 단계] 조회

    /** [1 단계] 상태별 건수. 조회 조건 중 상태 조건은 제외하고 센다(상태 칩 숫자가 서로 겹치지 않도록). */
    public AppointmentResponses.Summary getSummary(AppointmentSearchRequest condition) {
        administratorChecker.requireAdministrator();
        validatePeriod(condition);
        AppointmentSearchRequest withoutStatus = copyWithoutStatus(condition);
        return AppointmentResponses.Summary.from(mapper.selectSummary(withoutStatus));
    }

    /** [1 단계] 발령 목록(페이징). 변경 전/후 요약 문자열은 발령 유형에 맞춰 조립한다. */
    public PageResponse<AppointmentResponses.ListItem> getList(AppointmentSearchRequest condition) {
        administratorChecker.requireAdministrator();
        validatePeriod(condition);
        long totalCount = mapper.countList(condition);
        return PageResponse.ofLoaded(totalCount, condition, () -> {
            Names names = loadNames();
            return mapper.selectList(condition).stream()
                    .map(row -> AppointmentResponses.ListItem.of(row, beforeSummary(row, names), afterSummary(row, names)))
                    .toList();
        });
    }

    /** [1 단계] 발령 상세 */
    public AppointmentResponses.Detail getDetail(Long apptId) {
        administratorChecker.requireAdministrator();
        return AppointmentResponses.Detail.from(mapper.selectDetail(apptId)
                .orElseThrow(() -> new BusinessException(AppointmentErrorCode.NOT_FOUND)));
    }

    /** [1 단계] 겸직 현황(기준일 유효 겸직, 종료 임박 순) */
    public PageResponse<AppointmentResponses.Concurrent> getConcurrents(ConcurrentSearchRequest condition) {
        administratorChecker.requireAdministrator();
        LocalDate baseDate = condition.getBaseDate() == null ? DateTimeUtils.today() : condition.getBaseDate();
        long totalCount = mapper.countConcList(condition, baseDate);
        return PageResponse.ofLoaded(totalCount, condition, () -> {
            Names names = loadNames();
            return mapper.selectConcList(condition, baseDate).stream()
                    .map(row -> withDutyName(row, names))
                    .map(row -> AppointmentResponses.Concurrent.from(row, baseDate))
                    .toList();
        });
    }

    /** [1 단계] 대상자 현재 소속(원소속 + 겸직 + 재직 상태). 등록 팝업의 "현재" 영역에 쓴다. */
    public AppointmentResponses.Assignment getAssignments(Long userId, LocalDate baseDate) {
        administratorChecker.requireAdministrator();
        LocalDate base = baseDate == null ? DateTimeUtils.today() : baseDate;
        CamelHashMap user = mapper.selectUserSnapshot(userId)
                .orElseThrow(() -> new BusinessException(AppointmentErrorCode.USER_NOT_FOUND));
        Names names = loadNames();
        List<AppointmentResponses.Concurrent> concurrents = mapper.selectUserConcurrents(userId, base).stream()
                .map(row -> withDutyName(row, names))
                .map(row -> AppointmentResponses.Concurrent.from(row.set("userNm", user.getString("userNm"))
                        .set("empNo", user.getString("empNo")).set("mainDeptNm", user.getString("deptNm")), base))
                .toList();
        return new AppointmentResponses.Assignment(userId, user.getString("userNm"), user.getString("empNo"),
                user.getLong("deptId"), user.getString("deptNm"), user.getString("positionCode"), user.getString("positionNm"),
                user.getString("dutyCode"), user.getString("dutyNm"), user.getString("employeeStatus"),
                user.getString("accountUseYn"), concurrents);
    }

    // ------------------------------------------------------------------ [2 단계] 사전 검증

    /** [2 단계] 저장하지 않고 업무 규칙만 검증해 오류·경고·미리보기를 돌려준다. */
    public AppointmentResponses.Validation validate(AppointmentBaseRequest request) {
        administratorChecker.requireAdministrator();
        return validator.validate(request, null, true).toResponse();
    }

    // ------------------------------------------------------------------ [3 단계] 등록·수정·일괄 처리

    /**
     * 메소드명 : create
     * 하는 일  : [3 단계] 발령을 등록하고, 적용일이 오늘이거나 과거(소급)면 곧바로 적용한다. 미래면 적용대기로 둔다.
     * @throws BusinessException 검증 오류(APT_xxx). 즉시 적용이 실패하면 발령은 적용실패로 남고 오류를 돌려준다.
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED) // 등록과 적용을 각각 독립 트랜잭션으로 처리
    public AppointmentResponses.Created create(AppointmentCreateRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        AppointmentResponses.Created created = commandService.register(request, loginId);
        if (request.getApplyDate().isAfter(DateTimeUtils.today())) {
            return created; // 미래 적용일 → 적용대기, 배치가 적용일에 반영
        }
        applyWithFailureRecord(created.apptId(), null, loginId, false, null);
        return new AppointmentResponses.Created(created.apptId(), created.apptNo(), ApptStatus.APPLIED);
    }

    /** [3 단계] 적용대기·수기 발령 수정 */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public AppointmentResponses.Saved update(Long apptId, AppointmentUpdateRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        return commandService.update(apptId, request, loginId);
    }

    /** [3 단계] 선택 발령 일괄 취소. 적용대기·수기 발령만 취소하고 나머지는 제외로 보고한다. */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public AppointmentResponses.BulkResult cancelBulk(AppointmentBulkRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        List<AppointmentResponses.BulkItem> items = new ArrayList<>();
        for (AppointmentBulkRequest.Item selection : request.selections()) {
            Long apptId = selection.apptId();
            CamelHashMap row = mapper.selectDetail(apptId).orElse(null);
            if (row == null) {
                items.add(new AppointmentResponses.BulkItem(apptId, null, RESULT_FAILED, REASON_NOT_FOUND));
                continue;
            }
            String excluded = cancelExclusionReason(row);
            if (excluded != null) {
                items.add(new AppointmentResponses.BulkItem(apptId, row.getString("apptNo"), RESULT_EXCLUDED, excluded));
                continue;
            }
            items.add(runOne(apptId, row.getString("apptNo"), REASON_CANCELED,
                    () -> commandService.cancelOne(apptId, selection.version(), request.getReason(), loginId)));
        }
        return toBulkResult(items);
    }

    /** [3 단계] 선택 발령 즉시적용. 적용일을 오늘로 당겨 반영하고, 실패한 건은 적용실패로 기록한다. */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public AppointmentResponses.BulkResult applyBulk(AppointmentBulkRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        List<AppointmentResponses.BulkItem> items = new ArrayList<>();
        for (AppointmentBulkRequest.Item selection : request.selections()) {
            Long apptId = selection.apptId();
            CamelHashMap row = mapper.selectDetail(apptId).orElse(null);
            if (row == null) {
                items.add(new AppointmentResponses.BulkItem(apptId, null, RESULT_FAILED, REASON_NOT_FOUND));
                continue;
            }
            ApptStatus status = ApptStatus.fromDbCode(row.getString("statusDbCode"));
            if (status != ApptStatus.RESERVED && status != ApptStatus.FAILED) {
                items.add(new AppointmentResponses.BulkItem(apptId, row.getString("apptNo"), RESULT_EXCLUDED,
                        AppointmentErrorCode.ALREADY_PROCESSED.getMessage()));
                continue;
            }
            items.add(runOne(apptId, row.getString("apptNo"), REASON_APPLIED,
                    () -> applyWithFailureRecord(apptId, selection.version(), loginId, true, request.getReason())));
        }
        return toBulkResult(items);
    }

    /**
     * 메소드명 : applyDue
     * 하는 일  : [3 단계] 기준일까지 적용일이 도래한 적용대기 발령을 건별로 적용한다(적용 배치 본문).
     *            한 건이 실패해도 나머지는 계속하고, 실패 건은 적용실패와 사유를 남긴다.
     * @return 성공 건수
     * [사용처] AppointmentApplyScheduler (매일 00:10)
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public int applyDue(LocalDate baseDate) {
        int success = 0;
        int failed = 0;
        for (Long apptId : mapper.selectDueIds(baseDate)) {
            try {
                applyWithFailureRecord(apptId, null, AppointmentCommandService.SYSTEM_ACTOR, false, null);
                success++;
            } catch (RuntimeException error) {
                failed++; // 실패 사유는 applyWithFailureRecord 가 이미 기록했다
            }
        }
        log.info("[인사발령] 적용 배치 완료: baseDate={}, 성공={}, 실패={}", baseDate, success, failed);
        return success;
    }

    // ------------------------------------------------------------------ [2 단계] 엑셀

    /** [2 단계] 조회 조건 기준 엑셀. 사번·성명·부서만 담고, 다운로드 이력(개인정보 접근 이력)을 남긴다. */
    @Transactional // 쓰기 트랜잭션: 엑셀 생성이 실패하면 다운로드 이력도 롤백 (실제 내려받은 것만 기록)
    public ExportFile export(AppointmentSearchRequest condition, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        validatePeriod(condition);
        if (mapper.countList(condition) > EXPORT_MAX_ROWS) {
            throw new BusinessException(AppointmentErrorCode.EXPORT_LIMIT_EXCEEDED);
        }
        List<CamelHashMap> rows = mapper.selectExportList(condition, EXPORT_MAX_ROWS);
        logRecorder.recordPersonalDataAccess(loginId, LOG_TARGET_TYPE, LogRecorder.TARGET_LIST, AccessAction.EXPORT.code(),
                "인사발령 엑셀 " + rows.size() + "건", clientIp);
        Names names = loadNames();
        List<CamelHashMap> exportRows = rows.stream().map(row -> row
                .set("beforeSummary", beforeSummary(row, names)).set("afterSummary", afterSummary(row, names))).toList();
        return ExcelUtils.toTimestampedExportFile(EXPORT_FILE_PREFIX, EXPORT_SHEET_NAME, exportColumns(), exportRows);
    }

    // ------------------------------------------------------------------ 내부 처리

    /** 적용 1건: 실패하면 적용 트랜잭션은 롤백되므로 별도 트랜잭션으로 적용실패와 사유를 남긴 뒤 예외를 다시 던진다. */
    private void applyWithFailureRecord(Long apptId, Integer version, String actor, boolean moveToToday, String reason) {
        try {
            commandService.applyOne(apptId, version, actor, moveToToday, reason);
        } catch (BusinessException error) {
            if (error.getErrorCode() != AppointmentErrorCode.VERSION_CONFLICT) {
                recordFailure(apptId, version, actor, error.getErrorCode().getMessage());
            }
            throw error;
        } catch (RuntimeException error) {
            log.warn("[인사발령] 적용 오류: apptId={}, errorType={}", apptId, error.getClass().getSimpleName());
            recordFailure(apptId, version, actor, AppointmentErrorCode.APPLY_FAILED.getMessage());
            throw new BusinessException(AppointmentErrorCode.APPLY_FAILED);
        }
    }

    private void recordFailure(Long apptId, Integer version, String actor, String failReason) {
        try {
            commandService.markFailed(apptId, version, failReason, actor);
        } catch (RuntimeException error) { // 실패 기록 자체가 실패해도 원래 오류를 우선한다
            log.warn("[인사발령] 실패 기록 오류: apptId={}, errorType={}", apptId, error.getClass().getSimpleName());
        }
    }

    /** 건별 실행 + 결과 수집. 업무 오류는 사유를, 그 외 오류는 일반 문구만 응답에 담는다(내부 정보 비노출). */
    private AppointmentResponses.BulkItem runOne(Long apptId, String apptNo, String successReason, Runnable action) {
        try {
            action.run();
            return new AppointmentResponses.BulkItem(apptId, apptNo, RESULT_SUCCESS, successReason);
        } catch (BusinessException error) {
            return new AppointmentResponses.BulkItem(apptId, apptNo, RESULT_FAILED, error.getErrorCode().getMessage());
        } catch (RuntimeException error) {
            log.warn("[인사발령] 일괄 처리 오류: apptId={}, errorType={}", apptId, error.getClass().getSimpleName());
            return new AppointmentResponses.BulkItem(apptId, apptNo, RESULT_FAILED, REASON_UNEXPECTED);
        }
    }

    /** 취소 대상이 아닌 이유(적용완료·취소·HR 원천). 취소할 수 있으면 null. */
    private String cancelExclusionReason(CamelHashMap row) {
        if (SRC_HR.equals(row.getString("srcTypeCode"))) {
            return AppointmentErrorCode.HR_LOCKED.getMessage();
        }
        if (ApptStatus.fromDbCode(row.getString("statusDbCode")) != ApptStatus.RESERVED) {
            return AppointmentErrorCode.ALREADY_PROCESSED.getMessage();
        }
        return null;
    }

    private AppointmentResponses.BulkResult toBulkResult(List<AppointmentResponses.BulkItem> items) {
        int success = (int) items.stream().filter(item -> RESULT_SUCCESS.equals(item.result())).count();
        int excluded = (int) items.stream().filter(item -> RESULT_EXCLUDED.equals(item.result())).count();
        return new AppointmentResponses.BulkResult(items.size(), success, excluded, items.size() - success - excluded, items);
    }

    /** 조회 기간 검증: 시작일 <= 종료일, 최대 1년 */
    private void validatePeriod(AppointmentSearchRequest condition) {
        LocalDate from = condition.getApplyFrom();
        LocalDate to = condition.getApplyTo();
        if (to.isBefore(from) || to.isAfter(from.plusYears(MAX_PERIOD_YEARS))) {
            throw new BusinessException(AppointmentErrorCode.PERIOD_INVALID);
        }
    }

    /** 요약 건수는 상태 조건 없이 센다. 요청 객체를 바꾸지 않도록 복사한다. */
    private AppointmentSearchRequest copyWithoutStatus(AppointmentSearchRequest source) {
        AppointmentSearchRequest copy = new AppointmentSearchRequest();
        copy.setApplyFrom(source.getApplyFrom());
        copy.setApplyTo(source.getApplyTo());
        copy.setApptTypes(source.getApptTypes());
        copy.setDeptId(source.getDeptId());
        copy.setIncludeChild(source.isIncludeChild());
        copy.setSrcTypeCode(source.getSrcTypeCode());
        copy.setKeyword(StringUtils.trimToNull(source.getKeyword()));
        return copy;
    }

    // ---- 변경 전/후 요약 문자열 (이동=부서/직급, 승진=직급, 직책=직책, 겸직=겸직 부서, 재직=상태) ----

    /** 직급·직책 코드 → 이름 사전 (조회마다 1회 로드) */
    private record Names(Map<String, String> positions, Map<String, String> duties) {
        String position(String code) {
            return code == null ? null : positions.getOrDefault(code, code);
        }

        String duty(String code) {
            return code == null ? null : duties.getOrDefault(code, code);
        }
    }

    private Names loadNames() {
        return new Names(toNameMap(AppointmentValidator.POSITION_GROUP), toNameMap(AppointmentValidator.DUTY_GROUP));
    }

    private Map<String, String> toNameMap(String group) {
        Map<String, String> map = new HashMap<>();
        for (CamelHashMap row : mapper.selectCodeNames(group)) {
            map.put(row.getString("codeVal"), row.getString("codeNm"));
        }
        return map;
    }

    private CamelHashMap withDutyName(CamelHashMap row, Names names) {
        return row.set("dutyNm", names.duty(row.getString("dutyCode")));
    }

    private String beforeSummary(CamelHashMap row, Names names) {
        String type = row.getString("apptType");
        return switch (type == null ? "" : type) {
            case "PROMOTE" -> join(row.getString("beforeDeptNm"), names.position(row.getString("beforePositionCode")));
            case "DUTY" -> join(row.getString("beforeDeptNm"), names.duty(row.getString("beforeDutyCode")));
            default -> join(row.getString("beforeDeptNm"), names.position(row.getString("beforePositionCode")));
        };
    }

    private String afterSummary(CamelHashMap row, Names names) {
        String type = row.getString("apptType");
        return switch (type == null ? "" : type) {
            case "CONC" -> "(겸)" + join(row.getString("afterDeptNm"), names.duty(row.getString("afterDutyCode")));
            case "CONC_END" -> "(겸직해제)" + join(row.getString("afterDeptNm"), null);
            case "LEAVE", "RETURN", "RESIGN" -> join(row.getString("beforeDeptNm"), employmentLabel(row.getString("afterUserStatus")));
            case "PROMOTE" -> join(row.getString("beforeDeptNm"), names.position(row.getString("afterPositionCode")));
            case "DUTY" -> join(row.getString("beforeDeptNm"), names.duty(row.getString("afterDutyCode")));
            default -> join(row.getString("afterDeptNm"), names.position(row.getString("afterPositionCode")));
        };
    }

    private String employmentLabel(String status) {
        if ("ON_LEAVE".equals(status)) {
            return "휴직";
        }
        if ("RETIRED".equals(status)) {
            return "퇴사";
        }
        return "재직";
    }

    private String join(String dept, String detail) {
        String left = StringUtils.defaultIfBlank(dept, SUMMARY_NONE);
        return StringUtils.isBlank(detail) ? left : left + "/" + detail;
    }

    private List<ExcelColumn<CamelHashMap>> exportColumns() {
        return List.of(
                new ExcelColumn<>("발령번호", row -> row.getString("apptNo")),
                new ExcelColumn<>("적용일", row -> String.valueOf(row.getLocalDate("applyDate"))),
                new ExcelColumn<>("유형", row -> row.getString("apptType")),
                new ExcelColumn<>("성명", row -> row.getString("userNm")),
                new ExcelColumn<>("사번", row -> row.getString("empNo")),
                new ExcelColumn<>("변경 전", row -> row.getString("beforeSummary")),
                new ExcelColumn<>("변경 후", row -> row.getString("afterSummary")),
                new ExcelColumn<>("원천", row -> row.getString("srcTypeCode")),
                new ExcelColumn<>("상태", row -> {
                    ApptStatus status = ApptStatus.fromDbCode(row.getString("statusDbCode"));
                    return status == null ? row.getString("statusDbCode") : status.name();
                }));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 발령 조회·사전검증·등록·수정·일괄 취소·즉시적용·엑셀·적용 배치 본문.
 * - 의존 방향 : module.system.appointment → global·shared 만 (사용자·직원·겸직 테이블은 자체 Mapper 로 처리, 타 모듈 Service 미참조).
 * - 데이터 흐름 : 요청 → Controller(@Valid) → 관리자 확인 → (사전검증) → CommandService(건별 트랜잭션) → tb_user_transfer + 사용자·직원·겸직·권한 반영 → 이력.
 * - 재사용 공통 모듈 : AdministratorChecker, PageResponse/PageCondition, CamelHashMap, ExcelUtils, LogRecorder, HistoryRecorder, DateTimeUtils, BusinessException.
 * - 보안[주의]: 관리자 권한 서버 재확인, 퇴사 시 권한 전체 회수와 세션 무효화(auth_version), 엑셀 다운로드 이력, 오류 응답에 내부 정보 미포함.
 * - TODO:[개선안] 부서 데이터 범위(ROLE_HR_ADMIN 부서 한정)와 인사연동 사용자그룹 자동 편입·제외는 사용자그룹-부서 연결 기준이 없어 미구현 [확인 필요].
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 건별 트랜잭션 : 여러 건을 한 트랜잭션으로 묶으면 한 건 실패에 전부 롤백된다. 일괄 처리는 건마다 별도 Bean 의 REQUIRES_NEW 로 나눠 부분 성공을 허용한다.
 * 2) 적용 시점 재검증 : 예약 때 통과한 규칙도 적용일에는 달라질 수 있다(부서 폐지·겸직 중복). 반영 직전에 같은 검증을 다시 돌려 잘못된 반영을 막는다.
 * ============================================================================
 */
