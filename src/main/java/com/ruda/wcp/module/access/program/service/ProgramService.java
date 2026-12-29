package com.ruda.wcp.module.access.program.service;

import java.time.LocalDateTime;
import java.util.List;

import com.ruda.wcp.global.api.AvailabilityResponse;
import com.ruda.wcp.global.excel.ExcelUtils;
import com.ruda.wcp.global.excel.ExcelUtils.ExcelColumn;
import com.ruda.wcp.global.api.ExportFile;
import java.util.Map;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.audit.HistoryRecorder;
import com.ruda.wcp.global.audit.HistoryMapper;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.access.program.ProgramErrorCode;
import com.ruda.wcp.module.access.program.ProgramPatterns;
import com.ruda.wcp.module.access.program.dto.request.ApiPermissionSaveRequest;
import com.ruda.wcp.module.access.program.dto.request.ProgramSaveRequest;
import com.ruda.wcp.module.access.program.dto.request.ProgramSearchRequest;
import com.ruda.wcp.module.access.program.dto.response.ApiPermissionResponse;
import com.ruda.wcp.module.access.program.dto.response.ProgramResponse;
import com.ruda.wcp.module.access.program.mapper.ProgramMapper;
import com.ruda.wcp.module.access.program.model.Program;
import com.ruda.wcp.global.security.AdministratorChecker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.program.service.ProgramService
 * 프로그램 목적: 프로그램·API 관리와 권한그룹별 API 호출 허용 설정
 *  - 업무 설명: 최고관리자만 접근한다. API 호출 허용은 메뉴 권한과 별개로 서버가 차단 근거로 쓰는 기준 데이터다(실제 차단 적용은 별도 인가 필터 연계가 필요하다).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * 2026.11.25  WCPS    화면·배치 유형, 버튼, 화면→API 보안 매핑 저장 추가
 * ============================================================================
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProgramService {

    private final ProgramMapper programMapper;
    private static final String HISTORY_TARGET = "PROGRAM";
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder;
    private final HistoryMapper historyMapper;

    public record LinkedMenu(Long menuId, String menuCode, String menuNm, Long sysId, String useYn, long roleCount) {}
    public record ProgramHistory(Long id, LocalDateTime changedAt, String actor, String action,
            String before, String after) {}

    public List<LinkedMenu> getLinkedMenus(Long progId) {
        administratorChecker.requireAdministrator();
        findSummary(progId);
        return programMapper.selectLinkedMenus(progId).stream()
                .map(row -> new LinkedMenu(row.getLong("menuId"), row.getString("menuCode"), row.getString("menuNm"),
                        row.getLong("sysId"), row.getString("useYn"), row.getLong("roleCount", 0L)))
                .toList();
    }

    public PageResponse<ProgramHistory> getHistories(Long progId, PageCondition page) {
        administratorChecker.requireAdministrator();
        return PageResponse.ofLoaded(historyMapper.countResourceHistory(HISTORY_TARGET, progId, null), page,
                () -> historyMapper.selectResourceHistory(HISTORY_TARGET, progId, null, page).stream()
                        .map(row -> new ProgramHistory(row.getLong("id"), row.getLocalDateTime("changedAt"),
                                row.getString("actor"), row.getString("action"), row.getString("beforeText"),
                                row.getString("afterText"))).toList());
    }

    @com.fasterxml.jackson.databind.annotation.JsonNaming(com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ApiCandidate(String httpMethod, String path, String apiNm, String ownerProgramCode) {}

    @com.fasterxml.jackson.databind.annotation.JsonNaming(com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RouteAvailability(boolean available, String ownerProgramCode) {}

    public List<ApiCandidate> getApiCatalog(Long sysId, String method, String path, boolean unmappedOnly) {
        administratorChecker.requireAdministrator();
        return programMapper.selectApiCatalog(sysId, method, path, unmappedOnly).stream()
                .map(row -> new ApiCandidate(row.getString("httpMethod"), row.getString("progUrl"),
                        row.getString("progNm"), row.getString("ownerProgramCode"))).toList();
    }

    public RouteAvailability checkRoute(Long sysId, String method, String path, Long excludeProgramId) {
        administratorChecker.requireAdministrator();
        requireSafePath(path);
        String owner = programMapper.selectRouteOwner(sysId, method, path, excludeProgramId);
        return new RouteAvailability(owner == null, owner);
    }

    private void record(ProgramResponse before, ProgramResponse after, String action) {
        ProgramResponse subject = after == null ? before : after;
        historyRecorder.recordMasterChange(HISTORY_TARGET, subject.progCode(), subject.progId(), action,
                describe(before), describe(after));
    }

    private static String describe(ProgramResponse row) {
        return row == null ? null : StringUtils.truncate(row.progNm() + " | " + row.progType()
                + " | 사용=" + row.useYn() + " | API " + row.apiMappings().size() + "건", 500);
    }

    /**
     * 메소드명 : getPrograms
     * 하는 일  : API(프로그램) 목록을 검색·페이징 조회한다. 관리자만 조회할 수 있고 0건이면 상세 조회 없이 바로 빈 목록을 돌려준다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * @throws BusinessException COM_403 관리자 아님
     * <pre>
     *  [사용처] ProgramController.getPrograms
     * </pre>
     */
    public PageResponse<ProgramResponse> getPrograms(ProgramSearchRequest condition) {
        administratorChecker.requireAdministrator();
        long totalCount = programMapper.countProgramList(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<CamelHashMap> rows = programMapper.selectProgramList(condition);
        Map<Long, List<CamelHashMap>> mappings = loadMappings(rows);
        List<ProgramResponse> content = rows.stream()
                .map(row -> ProgramResponse.from(row, mappings.getOrDefault(row.getLong("progId"), List.of()))).toList();
        return PageResponse.of(content, totalCount, condition);
    }

    public ExportFile exportPrograms(ProgramSearchRequest condition) {
        administratorChecker.requireAdministrator();
        List<CamelHashMap> rows = programMapper.selectProgramExport(condition);
        if (rows.size() > 10_000) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        return ExcelUtils.toExportFile("programs.xlsx", "프로그램", List.of(
                new ExcelColumn<>("프로그램 코드", row -> row.getString("progCode")),
                new ExcelColumn<>("프로그램 이름", row -> row.getString("progNm")),
                new ExcelColumn<>("유형", row -> row.getString("progTypeCd")),
                new ExcelColumn<>("경로", row -> row.getString("progUrl")),
                new ExcelColumn<>("사용 여부", row -> row.getString("useYn"))), rows);
    }

    /** [1 단계] 상세와 API 연결 목록은 목록 화면과 같은 응답 변환을 사용한다. */
    public ProgramResponse getProgram(Long progId) {
        administratorChecker.requireAdministrator();
        return findSummary(progId);
    }

    public AvailabilityResponse checkCode(String code) {
        administratorChecker.requireAdministrator();
        return new AvailabilityResponse(code, programMapper.countProgramByCode(code) == 0);
    }

    /**
     * 메소드명 : createProgram
     * 하는 일  : API 를 등록한다. 코드 필수·URL 안전성·코드 중복을 확인하고 연결할 메뉴가 있으면 함께 연결한다.
     * @param request API 등록 요청
     * @return 등록된 API 요약
     * @throws BusinessException COM_400 코드 없음·URL 부적합, PROGRAM_DUPLICATED, MENU_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] ProgramController.createProgram
     * </pre>
     */
    @Transactional
    public ProgramResponse createProgram(ProgramSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        if (StringUtils.isBlank(request.getProgCode())) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        requireValidUrl(request);
        if (programMapper.countProgramByCode(request.getProgCode()) > 0) {
            throw new BusinessException(ProgramErrorCode.PROGRAM_DUPLICATED);
        }
        Long menuId = findMenuId(request.getMenuCode());
        Program program = request.toModel(null);
        program.markCreatedBy(loginId);
        programMapper.insertProgram(program);
        log.info("[PROGRAM] 등록 완료: progId={}, type={}", program.getProgId(), program.getProgTypeCd());
        linkMenu(program.getProgId(), menuId, loginId);
        replaceMappings(program.getProgId(), request, loginId);
        ProgramResponse saved = findSummary(program.getProgId());
        record(null, saved, HistoryRecorder.MASTER_CREATE);
        return saved;
    }

    /**
     * 메소드명 : updateProgram
     * 하는 일  : API 를 수정한다. API 코드는 업무 키라 변경하지 않고, 연결 메뉴는 요청 값으로 다시 맞춘다.
     * @param progId API PK
     * @param request API 수정 요청
     * @return 수정된 API 요약
     * @throws BusinessException PROGRAM_NOT_FOUND, MENU_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] ProgramController.updateProgram
     * </pre>
     */
    @Transactional
    public ProgramResponse updateProgram(Long progId, ProgramSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        lockProgram(progId, request.getVersion());
        ProgramResponse before = findSummary(progId);
        requireValidUrl(request);
        Long menuId = findMenuId(request.getMenuCode());
        Program program = request.toModel(progId);
        program.markUpdatedBy(loginId);
        programMapper.updateProgram(program); // API 코드는 업무 키라 변경하지 않는다
        log.info("[PROGRAM] 수정 완료: progId={}", progId);
        linkMenu(progId, menuId, loginId);
        replaceMappings(progId, request, loginId);
        ProgramResponse saved = findSummary(progId);
        record(before, saved, HistoryRecorder.MASTER_UPDATE);
        return saved;
    }

    /**
     * 메소드명 : deleteProgram
     * 하는 일  : 메뉴·역할 권한에 연결되지 않은 프로그램과 해당 프로그램의 API 연결을 삭제한다.
     * @param progId API PK
     * @throws BusinessException PROGRAM_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] ProgramController.deleteProgram
     * </pre>
     */
    @Transactional
    public void deleteProgram(Long progId) {
        deleteProgram(progId, null);
    }

    @Transactional
    public void deleteProgram(Long progId, LocalDateTime version) {
        administratorChecker.requireAdministrator();
        lockProgram(progId, version);
        // 프로그램 삭제로 접근 권한이나 메뉴 연결이 함께 없어지지 않도록 먼저 해제해야 한다.
        if (programMapper.countProgramLinks(progId) > 0) {
            throw new BusinessException(ProgramErrorCode.PROGRAM_IN_USE);
        }
        ProgramResponse before = findSummary(progId);
        programMapper.deleteApiMappings(progId);
        programMapper.deleteProgram(progId);
        record(before, null, HistoryRecorder.MASTER_DELETE);
        log.info("[API] 삭제 완료: progId={}", progId);
    }

    private void lockProgram(Long progId, LocalDateTime version) {
        CamelHashMap row = programMapper.lockProgram(progId);
        if (row == null) {
            throw new BusinessException(ProgramErrorCode.PROGRAM_NOT_FOUND);
        }
        if (version != null && !version.equals(row.getLocalDateTime("updatedAt"))) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
    }

    /**
     * 메소드명 : getApiPermissions
     * 하는 일  : 권한그룹에 부여된 API 권한 목록을 조회한다. 권한그룹이 없으면 거부한다.
     * @param authorGrpId 권한그룹 PK
     * @return API 권한 목록
     * @throws BusinessException ROLE_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] ProgramController.getApiPermissions
     * </pre>
     */
    public List<ApiPermissionResponse> getApiPermissions(Long authorGrpId) {
        administratorChecker.requireAdministrator();
        requireRole(authorGrpId);
        return programMapper.selectApiPermissions(authorGrpId).stream().map(ApiPermissionResponse::from).toList();
    }

    /**
     * 메소드명 : saveApiPermissions
     * 하는 일  : 권한그룹의 API 호출 허용을 통째로 교체한다(기존 삭제 후 새 목록 등록). 모든 API 가 사용 중이어야 한다
     * @throws BusinessException 권한그룹 없음(PRG_005), 없거나 미사용인 API 포함(PRG_006)
     */
    @Transactional
    public void saveApiPermissions(Long authorGrpId, ApiPermissionSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        requireRole(authorGrpId);
        List<Long> ids = request.getPermissions().stream().map(ApiPermissionSaveRequest.Item::getProgId).distinct().toList();
        if (!ids.isEmpty() && programMapper.countUsablePrograms(ids) != ids.size()) {
            throw new BusinessException(ProgramErrorCode.PERMISSION_TARGET_INVALID);
        }
        List<ProgramMapper.ProgramPermission> rows = request.getPermissions().stream()
                .collect(java.util.stream.Collectors.toMap(ApiPermissionSaveRequest.Item::getProgId, ApiPermissionSaveRequest.Item::getAccessYn, (a, b) -> b))
                .entrySet().stream().map(e -> new ProgramMapper.ProgramPermission(e.getKey(), e.getValue())).toList();
        programMapper.deleteAuthorLinks(authorGrpId);
        if (!rows.isEmpty()) {
            programMapper.insertAuthorLinks(authorGrpId, rows, loginId);
        }
    }

    /**
     * 메소드명 : requireValidUrl
     * 하는 일  : 유형(화면·API·배치)에 맞는 경로 형식인지 검사한다. 화면은 .html 허용, 배치는 Job ID 형식, API 는 기존 규칙.
     * @throws BusinessException PROGRAM_INVALID_PATH
     */
    private void requireValidUrl(ProgramSaveRequest request) {
        String type = request.resolvedType();
        String url = request.getProgUrl();
        if ("BAT".equals(type)) {
            if (!url.matches(ProgramPatterns.BAT_URL)) {
                throw new BusinessException(ProgramErrorCode.PROGRAM_INVALID_PATH);
            }
            return;
        }
        String pattern = "SCR".equals(type) ? ProgramPatterns.SCR_URL : ProgramPatterns.API_URL;
        if (!url.matches(pattern)) {
            throw new BusinessException(ProgramErrorCode.PROGRAM_INVALID_PATH);
        }
        requireSafePath(url);
        if (request.getApiMappings() != null) {
            request.getApiMappings().forEach(mapping -> requireSafePath(mapping.getPath()));
        }
    }

    /** 화면(SCR)만 보안 매핑을 갖는다. 저장 시 전체 교체하고, 다른 유형이면 남은 매핑을 지운다 */
    private void replaceMappings(Long progId, ProgramSaveRequest request, String loginId) {
        programMapper.deleteApiMappings(progId);
        List<ProgramSaveRequest.ApiMapping> mappings = request.getApiMappings();
        if ("SCR".equals(request.resolvedType()) && mappings != null && !mappings.isEmpty()) {
            programMapper.insertApiMappings(progId, mappings, loginId);
        }
    }

    /** 목록 행들의 보안 매핑을 한 번에 조회해 프로그램 ID 별로 묶는다 */
    private Map<Long, List<CamelHashMap>> loadMappings(List<CamelHashMap> rows) {
        List<Long> screenIds = rows.stream().filter(row -> "SCR".equals(row.getString("progTypeCd"))).map(row -> row.getLong("progId")).toList();
        if (screenIds.isEmpty()) {
            return Map.of();
        }
        return programMapper.selectApiMappings(screenIds).stream().collect(Collectors.groupingBy(row -> row.getLong("progId")));
    }

    /** 경로가 / 로 시작하고 .. 와 // 를 포함하지 않는지 검사 (패턴 검증에 더한 서버 규칙) */
    private void requireSafePath(String path) {
        if (!path.startsWith("/") || path.contains("..") || path.contains("//")) {
            throw new BusinessException(ProgramErrorCode.PROGRAM_INVALID_PATH);
        }
    }

    /**
     * 메소드명 : findMenuId
     * 하는 일  : 메뉴 코드로 메뉴 PK 를 찾는다. 코드가 비어 있으면 연결 없음(null)이고, 코드가 있는데 메뉴가 없으면 예외다.
     * @param menuCode 메뉴 코드(선택)
     * @return 메뉴 PK 또는 null
     * @throws BusinessException MENU_NOT_FOUND
     * <pre>
     *  [사용처] createProgram, updateProgram
     * </pre>
     */
    private Long findMenuId(String menuCode) {
        if (StringUtils.isBlank(menuCode)) {
            return null;
        }
        Long menuId = programMapper.selectMenuIdByCode(menuCode);
        if (menuId == null) {
            throw new BusinessException(ProgramErrorCode.MENU_NOT_FOUND);
        }
        return menuId;
    }

    /** 프로그램 1건에 메뉴 연결을 1개로 맞춘다(기존 연결 삭제 후 있으면 새로 연결) */
    private void linkMenu(Long progId, Long menuId, String loginId) {
        programMapper.deleteMenuLinks(progId);
        if (menuId != null) {
            programMapper.insertMenuLink(menuId, progId, loginId);
        }
    }

    /**
     * 메소드명 : requireRole
     * 하는 일  : 권한그룹이 존재하는지 확인한다.
     * @param authorGrpId 권한그룹 PK
     * @throws BusinessException ROLE_NOT_FOUND
     * <pre>
     *  [사용처] getApiPermissions
     * </pre>
     */
    private void requireRole(Long authorGrpId) {
        if (programMapper.countAuthorGroup(authorGrpId) == 0) {
            throw new BusinessException(ProgramErrorCode.ROLE_NOT_FOUND);
        }
    }

    /**
     * 메소드명 : findSummary
     * 하는 일  : API 요약 1건을 조회해 응답으로 변환한다.
     * @param progId API PK
     * @return API 요약
     * @throws BusinessException PROGRAM_NOT_FOUND
     * <pre>
     *  [사용처] create·update·delete 확인 및 응답 조립
     * </pre>
     */
    private ProgramResponse findSummary(Long progId) {
        CamelHashMap row = programMapper.selectProgramSummary(progId);
        if (row == null) {
            throw new BusinessException(ProgramErrorCode.PROGRAM_NOT_FOUND);
        }
        return ProgramResponse.from(row, loadMappings(List.of(row)).getOrDefault(progId, List.of()));
    }
}

/* ============================================================================
 * [코드 리뷰] 프로그램·API 관리 서비스. 데이터 흐름: 관리자 확인 → 경로·메뉴 검증 → 프로그램 저장 → 메뉴 연결 → 응답.
 * - API 호출 허용은 권한그룹 단위로 "통째로 교체"한다(삭제 후 재등록). 경로는 / 시작·.. 와 // 금지.
 * - TODO:[개선안] API 호출 허용은 기준 데이터만 저장한다. 실제 차단 필터 연결은 별도 승인 후 진행한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 경로 검증: 사용자가 입력한 URL 경로에 ../ 가 있으면 의도하지 않은 위치를 가리킬 수 있어 서버에서 걸러낸다.
 * 2) 전체 교체 저장: 변경분 계산 대신 기존 연결을 지우고 새 목록을 넣어 단순하고 일관되게 처리한다.
 * ============================================================================
 */
