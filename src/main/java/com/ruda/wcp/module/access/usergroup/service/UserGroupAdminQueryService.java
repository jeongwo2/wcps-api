package com.ruda.wcp.module.access.usergroup.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.excel.ExcelUtils;
import com.ruda.wcp.global.excel.ExcelUtils.ExcelColumn;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.access.usergroup.UserGroupErrorCode;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests.SyncRule;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminResponses;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminResponses.GroupTypes;
import com.ruda.wcp.module.access.usergroup.mapper.UserGroupAdminMapper;
import com.ruda.wcp.module.access.usergroup.mapper.UserGroupMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.AccessAction;
import com.ruda.wcp.global.audit.LogRecorder;

import lombok.RequiredArgsConstructor;

import static com.ruda.wcp.module.access.usergroup.service.UserGroupCodes.HISTORY_VALUE_MAX;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.service.UserGroupAdminQueryService
 * 프로그램 목적: 사용자 그룹 관리 조회(목록·상세·구성원·유효권한·이력·동기화 미리보기·엑셀)
 *  - 업무 설명: 조회 전용이며 최고관리자만 호출한다. 엑셀은 사유를 개인정보 접근 이력에 남긴다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 목록·상세·구성원  2) 유효 권한 집계  3) 미리보기  4) 엑셀
 * 코딩 순서 : ① 목록·상세 ② 이력·유효권한 ③ 미리보기 ④ 엑셀
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * 2026.12.14  WCPS    최초작성
 * 2026.12.22  WCPS    UserGroupAdminService(590줄)를 책임별로 분리 — 동작·API 변경 없음
 * ============================================================================
 */
@Service // 업무 서비스
@RequiredArgsConstructor // final 필드 생성자 주입
public class UserGroupAdminQueryService {

    private static final int EXPORT_MAX_ROWS = 50_000; // [확인 필요] 엑셀 최대 건수
    private static final String LOG_TARGET_TYPE = "USER_GROUP";
    private static final List<String> SCOPE_ORDER = List.of("SELF", "DEPT", "DIV", "ALL"); // 뒤쪽일수록 넓다
    private static final String[] PERM_COLUMNS = {"inquireYn", "createYn", "updateYn", "deleteYn", "exportYn"};

    private final UserGroupAdminMapper adminMapper;
    private final UserGroupMapper groupMapper;
    private final UserGroupSyncService syncService;
    private final AdministratorChecker administratorChecker;
    private final LogRecorder logRecorder;
    private final UserGroupGuard guard;

    // ------------------------------------------------------------------ [1 단계] 조회

    /** 그룹 목록 + 유형별 건수. */
    @Transactional(readOnly = true)
    public GroupAdminResponses.ListResult getList(GroupAdminRequests.Search condition) {
        administratorChecker.requireAdministrator();
        LocalDate base = condition.getEffectiveBaseDate();
        long total = adminMapper.countList(condition);
        List<GroupAdminResponses.ListItem> items = total == 0 ? List.of()
                : adminMapper.selectList(condition, base).stream().map(GroupAdminResponses.ListItem::from).toList();
        CamelHashMap counts = adminMapper.selectTypeCounts(condition);
        PageResponse<GroupAdminResponses.ListItem> page = PageResponse.of(items, total, condition);
        return new GroupAdminResponses.ListResult(page.content(), page.totalCount(), longOf(counts, "orgCnt"), longOf(counts, "manCnt"),
                page.page(), page.size(), page.totalPages());
    }

    /** 그룹 상세 + 연결 역할. */
    @Transactional(readOnly = true)
    public GroupAdminResponses.Detail getDetail(Long groupId) {
        administratorChecker.requireAdministrator();
        LocalDate today = DateTimeUtils.today();
        CamelHashMap row = adminMapper.selectDetail(groupId, today)
                .orElseThrow(() -> new BusinessException(UserGroupErrorCode.GROUP_NOT_FOUND));
        String ruleJson = row.getString("syncRuleJson");
        SyncRule rule = ruleJson == null || ruleJson.isBlank() ? null : JsonUtils.fromJson(ruleJson, SyncRule.class);
        List<GroupAdminResponses.RoleItem> roles = adminMapper.selectRoles(groupId, today).stream()
                .map(GroupAdminResponses.RoleItem::from).toList();
        return new GroupAdminResponses.Detail(groupId, row.getString("groupCode"), row.getString("groupNm"),
                GroupTypes.normalize(row.getString("groupTypeCode")), row.getString("bizDivCode"), row.getString("useYn"),
                row.getLocalDate("validFrom"), row.getLocalDate("validTo"), row.getString("groupDesc"), rule,
                row.getLocalDateTime("lastSyncAt"), row.getString("updatedBy"), row.getLocalDateTime("updatedAt"),
                row.getInt("version", 0), row.getInt("memberCnt", 0), roles);
    }

    /** 구성원 목록 + 퇴사·정지 인원. */
    @Transactional(readOnly = true)
    public GroupAdminResponses.MemberResult getMembers(Long groupId, GroupAdminRequests.MemberSearch condition) {
        administratorChecker.requireAdministrator();
        guard.requireExists(groupId);
        long total = adminMapper.countMembers(groupId, condition);
        List<GroupAdminResponses.MemberItem> items = total == 0 ? List.of()
                : adminMapper.selectMembers(groupId, condition).stream().map(GroupAdminResponses.MemberItem::from).toList();
        PageResponse<GroupAdminResponses.MemberItem> page = PageResponse.of(items, total, condition);
        return new GroupAdminResponses.MemberResult(page.content(), page.totalCount(),
                adminMapper.countInactiveMembers(groupId, condition.getEffectiveBaseDate()), page.page(), page.size(),
                page.totalPages());
    }

    /** 그룹 코드 사용 가능 여부. */
    @Transactional(readOnly = true)
    public GroupAdminResponses.Availability checkCode(String grpCode) {
        administratorChecker.requireAdministrator();
        return new GroupAdminResponses.Availability(groupMapper.countByCode(grpCode, null) == 0);
    }

    /** 삭제 가능 여부(유효 구성원·연결 역할이 없어야 한다). */
    @Transactional(readOnly = true)
    public GroupAdminResponses.DeleteCheck deleteCheck(Long groupId) {
        administratorChecker.requireAdministrator();
        guard.requireExists(groupId);
        LocalDate today = DateTimeUtils.today();
        int members = adminMapper.countUnexpiredMembers(groupId, today);
        int roles = adminMapper.countUnexpiredRoles(groupId, today);
        return new GroupAdminResponses.DeleteCheck(members == 0 && roles == 0, members, roles);
    }

    /** 변경 이력 목록. */
    @Transactional(readOnly = true)
    public PageResponse<GroupAdminResponses.HistoryItem> getHistories(Long groupId, GroupAdminRequests.HistorySearch condition) {
        administratorChecker.requireAdministrator();
        guard.requireExists(groupId);
        long total = adminMapper.countHistories(groupId, condition);
        List<GroupAdminResponses.HistoryItem> items = total == 0 ? List.of()
                : adminMapper.selectHistories(groupId, condition).stream().map(GroupAdminResponses.HistoryItem::from).toList();
        return PageResponse.of(items, total, condition);
    }

    /** 연결 역할들의 메뉴 권한 합집합. 플래그는 하나라도 Y 면 허용, 데이터 범위는 가장 넓은 값. */
    @Transactional(readOnly = true)
    public List<GroupAdminResponses.EffectivePerm> getEffectivePerms(Long groupId, GroupAdminRequests.EffectiveSearch condition) {
        administratorChecker.requireAdministrator();
        guard.requireExists(groupId);
        Map<Long, EffectiveAcc> acc = new LinkedHashMap<>();
        for (CamelHashMap row : adminMapper.selectEffectiveRows(groupId, DateTimeUtils.today(), condition.getSysId(),
                condition.getKeywordTrimmed())) {
            acc.computeIfAbsent(row.getLong("menuId"), id -> new EffectiveAcc(id, row.getString("menuNm"))).add(row);
        }
        return acc.values().stream().map(EffectiveAcc::toResponse)
                .filter(p -> !condition.isGrantedOnly() || p.inquire() || p.create() || p.update() || p.delete() || p.export())
                .toList();
    }

    /** 저장 전 규칙으로 대상 인원 미리보기. */
    @Transactional(readOnly = true)
    public GroupAdminResponses.RulePreview previewRule(GroupAdminRequests.SyncPreviewRule request) {
        administratorChecker.requireAdministrator();
        return syncService.previewRule(request.syncRule(), Objects.requireNonNullElseGet(request.baseDate(), DateTimeUtils::today));
    }

    /** 저장된 규칙 기준 편입·제외 대상 미리보기. */
    @Transactional(readOnly = true)
    public GroupAdminResponses.SyncPreview previewGroup(Long groupId, LocalDate baseDate) {
        administratorChecker.requireAdministrator();
        guard.requireExists(groupId);
        return syncService.previewGroup(groupId, Objects.requireNonNullElseGet(baseDate, DateTimeUtils::today));
    }

    // ------------------------------------------------------------------ 엑셀

    /** 엑셀 다운로드: 사유 필수, 개인정보 접근 이력 기록(실패 시 차단). 단일 시트 [확인 필요: 설계서는 2시트]. */
    @Transactional(readOnly = true)
    public ExportFile export(GroupAdminRequests.Export condition, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        if (adminMapper.countList(condition) > EXPORT_MAX_ROWS) {
            throw new BusinessException(UserGroupErrorCode.EXPORT_LIMIT_EXCEEDED);
        }
        List<CamelHashMap> rows = adminMapper.selectExportList(condition, condition.getEffectiveBaseDate(), EXPORT_MAX_ROWS);
        logRecorder.recordPersonalDataAccess(loginId, LOG_TARGET_TYPE, LogRecorder.TARGET_LIST, AccessAction.EXPORT.code(),
                StringUtils.truncate("사용자그룹 엑셀 " + rows.size() + "건 - " + condition.getReason(), HISTORY_VALUE_MAX), clientIp);
        return ExcelUtils.toTimestampedExportFile("사용자그룹", "사용자그룹", exportColumns(), rows);
    }

    private static List<ExcelColumn<CamelHashMap>> exportColumns() {
        return List.of(
                new ExcelColumn<>("그룹코드", row -> row.getString("groupCode")),
                new ExcelColumn<>("그룹명", row -> row.getString("groupNm")),
                new ExcelColumn<>("유형", row -> GroupTypes.normalize(row.getString("groupTypeCode"))),
                new ExcelColumn<>("업무구분", row -> row.getString("bizDivCode")),
                new ExcelColumn<>("연결 역할 수", row -> String.valueOf(row.getInt("roleCnt", 0))),
                new ExcelColumn<>("구성원 수", row -> String.valueOf(row.getInt("memberCnt", 0))),
                new ExcelColumn<>("퇴사·정지 인원", row -> String.valueOf(row.getInt("inactiveCnt", 0))),
                new ExcelColumn<>("사용", row -> row.getString("useYn")),
                new ExcelColumn<>("시작일", row -> dateText(row.getLocalDate("validFrom"))),
                new ExcelColumn<>("종료일", row -> dateText(row.getLocalDate("validTo"))));
    }

    // ------------------------------------------------------------------ 내부 처리

    private static String dateText(LocalDate date) {
        return date == null ? "" : date.toString();
    }

    private static long longOf(CamelHashMap row, String key) {
        Long value = row == null ? null : row.getLong(key);
        return value == null ? 0L : value;
    }

    private static final class EffectiveAcc {
        private final Long menuId;
        private final String menuNm;
        private final boolean[] flags = new boolean[PERM_COLUMNS.length];
        private int scopeRank = -1;
        private final Set<String> roleCodes = new LinkedHashSet<>();

        EffectiveAcc(Long menuId, String menuNm) {
            this.menuId = menuId;
            this.menuNm = menuNm;
        }

        void add(CamelHashMap row) {
            for (int i = 0; i < PERM_COLUMNS.length; i++) {
                flags[i] = flags[i] || YesNo.Y.equals(row.getString(PERM_COLUMNS[i]));
            }
            scopeRank = Math.max(scopeRank, SCOPE_ORDER.indexOf(row.getString("scopeCode")));
            roleCodes.add(row.getString("authorGrpCode"));
        }

        GroupAdminResponses.EffectivePerm toResponse() {
            return new GroupAdminResponses.EffectivePerm(menuId, menuNm, flags[0], flags[1], flags[2], flags[3], flags[4],
                    scopeRank < 0 ? null : SCOPE_ORDER.get(scopeRank), new ArrayList<>(roleCodes));
        }
    }
}
