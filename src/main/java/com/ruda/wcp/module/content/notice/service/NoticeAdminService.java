package com.ruda.wcp.module.content.notice.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.response.ExportFile;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.ExcelUtils;
import com.ruda.wcp.global.util.ExcelUtils.ExcelColumn;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.global.util.StringUtils;
import com.ruda.wcp.module.content.notice.NoticeErrorCode;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminRequests;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminRequests.IdVersion;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminResponses;
import com.ruda.wcp.module.content.notice.mapper.NoticeAdminMapper;
import com.ruda.wcp.shared.auth.AdministratorChecker;
import com.ruda.wcp.shared.history.HistoryRecorder;
import com.ruda.wcp.shared.log.AccessAction;
import com.ruda.wcp.shared.log.LogRecorder;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.service.NoticeAdminService
 * 프로그램 목적: 공지사항 관리(CSM_NOTI_MGT) 업무. 목록·상세, 임시저장·게시·예약, 상태 일괄 조치, 고정 순서, 열람 현황, 변경 이력을 처리한다.
 *  - 업무 설명: 저장 상태는 DRAFT/PUBLISHED/HIDDEN/DELETED 4종이고, 예약·게시중·종료는 기간으로 계산한다(저장하지 않음).
 *    관리자(최고관리자)만 접근하며 낙관적 잠금 version 은 행의 updated_at 이다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 저장 검증(기간·대상·첨부·고정)  2) 상태 전이 표 + 건별 부분 성공  3) 열람 집계·명단 엑셀(접근 이력)
 * 코딩 순서 : ① 조회 ② 저장 ③ 상태 조치 ④ 고정 ⑤ 열람 현황 ⑥ 이력
 * -----------------------------------------------------------------------
 * 변경이력
 * 2026.12.15  WCPS    최초작성 (설계서 SDS-CSM_NOTI_MGT)
 * ============================================================================
 */
@Service // 업무 로직 Bean 등록
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용. 쓰기 메서드만 @Transactional, 일괄 조치는 건별 TransactionTemplate
public class NoticeAdminService {

    private static final String ST_DRAFT = "DRAFT";
    private static final String ST_PUBLISHED = "PUBLISHED";
    private static final String ST_HIDDEN = "HIDDEN";
    private static final String ST_DELETED = "DELETED";
    private static final String SCOPE_ALL = "ALL";
    private static final String SCOPE_DEPT = "DEPT";
    private static final String YES = "Y";
    private static final String NO = "N";
    private static final String RESULT_SUCCESS = "SUCCESS";
    private static final String RESULT_FAIL = "FAIL";
    private static final String LOG_TARGET_TYPE = "NOTICE_READER";
    private static final String EXPORT_SHEET = "공지사항";
    private static final String EXPORT_PREFIX = "공지사항";
    private static final String READ_EXPORT_PREFIX = "공지열람명단";
    private static final int EXPORT_MAX = 10_000;
    private static final int MAX_PERIOD_DAYS = 366;
    private static final int DEFAULT_MONTHS = 3;
    private static final int CUT = 100;
    private static final int EXPORT_REASON_MIN = 10;

    private final NoticeAdminMapper mapper;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder;
    private final LogRecorder logRecorder;
    private final TransactionTemplate transactionTemplate;

    // ================================================================== ① 조회

    /**
     * 메소드명 : getNotices
     * 하는 일  : 공지 목록을 검색·페이징 조회한다(고정 공지 우선).
     * @param c 검색 조건
     * @return 목록 페이지
     * @throws BusinessException COM_403, NTC_014
     * <pre>
     *  [사용처] NoticeAdminController.getNotices
     * </pre>
     */
    public PageResponse<NoticeAdminResponses.NoticeRow> getNotices(NoticeAdminRequests.NoticeSearch c) {
        administratorChecker.requireAdministrator();
        Period period = periodOf(c);
        LocalDateTime now = DateTimeUtils.now();
        return PageResponse.ofLoaded(mapper.countNoticeList(c, now, period.from(), period.toExcl()), c,
                () -> mapper.selectNoticeList(c, now, period.from(), period.toExcl()).stream().map(NoticeAdminService::toRow).toList());
    }

    /**
     * 메소드명 : getSummary
     * 하는 일  : 상태 칩 건수를 구한다(상태 조건 제외, 삭제 제외).
     * @param c 검색 조건
     * @return 상태별 건수
     */
    public NoticeAdminResponses.NoticeSummary getSummary(NoticeAdminRequests.NoticeSearch c) {
        administratorChecker.requireAdministrator();
        Period period = periodOf(c);
        CamelHashMap s = mapper.selectNoticeSummary(c, DateTimeUtils.now(), period.from(), period.toExcl()).orElseGet(CamelHashMap::new);
        return new NoticeAdminResponses.NoticeSummary(s.getLong("total", 0), s.getLong("posting", 0), s.getLong("scheduled", 0),
                s.getLong("draft", 0), s.getLong("ended", 0), s.getLong("hidden", 0));
    }

    /**
     * 메소드명 : getNotice
     * 하는 일  : 공지 상세(대상 부서·첨부·열람 요약 포함). 게시 전(임시·예약) 공지는 열람 요약이 없다.
     * @param noticeId 공지 ID
     * @return 상세
     * @throws BusinessException NTC_001
     */
    public NoticeAdminResponses.NoticeDetail getNotice(Long noticeId) {
        administratorChecker.requireAdministrator();
        CamelHashMap d = mapper.selectNoticeDetail(noticeId, DateTimeUtils.now())
                .orElseThrow(() -> new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND));
        List<NoticeAdminResponses.TargetRow> targets = mapper.selectNoticeTargets(noticeId).stream()
                .map(t -> new NoticeAdminResponses.TargetRow(t.getLong("deptId"), t.getString("deptNm"), t.getString("includeSubYn"))).toList();
        Long fileGrpId = d.getLong("fileGrpId");
        List<NoticeAdminResponses.FileRow> files = fileGrpId == null ? List.of() : mapper.selectNoticeFiles(fileGrpId).stream()
                .map(f -> new NoticeAdminResponses.FileRow(f.getLong("fileId"), f.getString("fileNm"), f.getLong("fileSize", 0),
                        f.getString("scanStatusCode"))).toList();
        boolean started = ST_PUBLISHED.equals(d.getString("statusCode")) && !"SCHEDULED".equals(d.getString("dispStatus"));
        NoticeAdminResponses.ReadStat stat = started ? readStat(noticeId, d.getString("scope")) : null;
        return new NoticeAdminResponses.NoticeDetail(noticeId, d.getString("title"), d.getString("categoryNm"), d.getString("urgentYn"),
                d.getString("pinYn"), d.getInteger("pinOrdr"), d.getLocalDateTime("pinTo"), d.getString("scope"), d.getLong("postDeptId"),
                d.getString("postDeptNm"), d.getLocalDateTime("publishFrom"), d.getLocalDateTime("publishTo"), d.getString("statusCode"),
                d.getString("dispStatus"), d.getString("notifyYn"), d.getLocalDateTime("notifiedAt"), d.getString("body"), fileGrpId,
                d.getString("modReason"), d.getString("createdBy"), d.getString("updatedBy"), d.getLocalDateTime("updatedAt"), targets, files, stat,
                d.getLocalDateTime("version"));
    }

    /**
     * 메소드명 : getTargetCount
     * 하는 일  : 저장 전에 화면이 보여 줄 예상 대상 인원을 계산한다. scope=ALL 이면 전사.
     * @param scope ALL 또는 DEPT
     * @param deptIds 선택 부서
     * @param includeSubYn 하위 부서 포함(Y/N)
     * @return 대상 인원과 선택 부서 수
     */
    public NoticeAdminResponses.TargetCount getTargetCount(String scope, List<Long> deptIds, String includeSubYn) {
        administratorChecker.requireAdministrator();
        if (SCOPE_ALL.equals(scope)) {
            return new NoticeAdminResponses.TargetCount(mapper.countTargetUsers(null), 0);
        }
        if (deptIds == null || deptIds.isEmpty()) {
            return new NoticeAdminResponses.TargetCount(0, 0);
        }
        List<NoticeAdminRequests.Target> targets = deptIds.stream().map(id -> new NoticeAdminRequests.Target(id, includeSubYn)).toList();
        return new NoticeAdminResponses.TargetCount(mapper.countTargetUsers(expandDepts(targets)), deptIds.size());
    }

    /**
     * 메소드명 : exportNotices
     * 하는 일  : 공지 목록 엑셀(본문 제외, 최대 10,000건). 건수가 넘으면 기간을 줄이도록 오류로 알린다.
     * @param c 검색 조건
     * @return 엑셀 파일
     */
    public ExportFile exportNotices(NoticeAdminRequests.NoticeSearch c) {
        administratorChecker.requireAdministrator();
        Period period = periodOf(c);
        LocalDateTime now = DateTimeUtils.now();
        if (mapper.countNoticeList(c, now, period.from(), period.toExcl()) > EXPORT_MAX) {
            throw new BusinessException(NoticeErrorCode.EXPORT_TOO_MANY);
        }
        List<NoticeAdminResponses.NoticeRow> rows = mapper.selectNoticeExport(c, now, period.from(), period.toExcl(), EXPORT_MAX).stream()
                .map(NoticeAdminService::toRow).toList();
        List<ExcelColumn<NoticeAdminResponses.NoticeRow>> columns = List.of(
                new ExcelColumn<>("번호", NoticeAdminResponses.NoticeRow::noticeId), new ExcelColumn<>("제목", NoticeAdminResponses.NoticeRow::title),
                new ExcelColumn<>("구분", NoticeAdminResponses.NoticeRow::categoryNm), new ExcelColumn<>("공개대상", NoticeAdminResponses.NoticeRow::targetLabel),
                new ExcelColumn<>("게시시작", NoticeAdminResponses.NoticeRow::publishFrom), new ExcelColumn<>("게시종료", NoticeAdminResponses.NoticeRow::publishTo),
                new ExcelColumn<>("고정", NoticeAdminResponses.NoticeRow::pinOrdr), new ExcelColumn<>("상태", NoticeAdminResponses.NoticeRow::dispStatus),
                new ExcelColumn<>("첨부", NoticeAdminResponses.NoticeRow::fileCnt), new ExcelColumn<>("열람", NoticeAdminResponses.NoticeRow::readCnt),
                new ExcelColumn<>("게시부서", NoticeAdminResponses.NoticeRow::postDeptNm));
        return ExcelUtils.toTimestampedExportFile(EXPORT_PREFIX, EXPORT_SHEET, columns, rows);
    }

    // ================================================================== ② 저장

    /**
     * 메소드명 : saveNotice
     * 하는 일  : 공지를 등록(noticeId=null)하거나 수정한다. DRAFT 는 제목만, PUBLISH 는 기간·본문·대상·첨부·고정 상한을 모두 검증한다.
     * @param noticeId 수정이면 공지 ID, 등록이면 null
     * @param req 저장 요청
     * @return 저장 결과(화면 상태, 새 version)
     * @throws BusinessException NTC_002~010, COM_409(version 충돌)
     * <pre>
     *  [사용처] NoticeAdminController.createNotice / updateNotice
     *  [3 단계] 핵심 로직: 1) 입력 정리·검증 2) 행 잠금·상태 확인 3) 저장 4) 대상 부서 교체 5) 이력
     * </pre>
     */
    @Transactional
    public NoticeAdminResponses.SaveResult saveNotice(Long noticeId, NoticeAdminRequests.NoticeSave req) {
        String actor = administratorChecker.requireAdministrator();
        boolean publish = "PUBLISH".equals(req.action());
        LocalDateTime now = DateTimeUtils.now();
        CamelHashMap before = null;
        if (noticeId != null) { // 수정: 행 잠금 후 현재 상태 확인
            before = mapper.selectNoticeForUpdate(noticeId).orElseThrow(() -> new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND));
            if (req.version() == null) {
                throw new BusinessException(CommonErrorCode.INVALID_INPUT);
            }
            String cur = before.getString("statusCode");
            if (ST_DELETED.equals(cur) || (!publish && ST_PUBLISHED.equals(cur))) { // 삭제 공지 수정 불가, 게시중 공지는 임시저장 불가
                throw new BusinessException(NoticeErrorCode.STATE_INVALID);
            }
        }
        String body = StringUtils.stripTags(StringUtils.nvl(req.body(), "")).trim(); // 태그 제거 텍스트만 저장(정제기 없음)
        LocalDateTime from = req.publishFrom() == null && publish ? now : req.publishFrom();
        List<NoticeAdminRequests.Target> targets = distinctTargets(req.targets());
        if (publish) {
            validatePublish(req, body, from, targets);
        }
        if (SCOPE_DEPT.equals(req.scope()) && !targets.isEmpty()) {
            validateDepts(targets);
        }
        boolean pin = YES.equals(req.pinYn());
        if (pin && (req.pinOrdr() == null || (req.pinTo() != null && from != null && req.pinTo().isBefore(from)))) {
            throw new BusinessException(NoticeErrorCode.PIN_INVALID);
        }
        if (publish && pin) {
            checkPinLimit(noticeId, from, req.publishTo() != null ? req.publishTo() : req.pinTo());
        }
        CamelHashMap row = new CamelHashMap().set("title", req.title().trim()).set("categoryNm", req.categoryNm().trim()).set("body", body)
                .set("pinYn", req.pinYn()).set("pinOrdr", pin ? req.pinOrdr() : null).set("pinTo", pin ? req.pinTo() : null)
                .set("status", publish ? ST_PUBLISHED : ST_DRAFT).set("scope", req.scope())
                .set("targetDeptId", SCOPE_DEPT.equals(req.scope()) && !targets.isEmpty() ? targets.get(0).deptId() : null)
                .set("urgentYn", req.urgentYn()).set("postStartDate", from == null ? null : from.toLocalDate())
                .set("postEndDate", req.publishTo() == null ? null : req.publishTo().toLocalDate()).set("fileGrpId", req.fileGrpId())
                .set("publishFrom", from).set("publishTo", req.publishTo()).set("notifyYn", req.notifyYn())
                .set("postDeptId", req.postDeptId()).set("actor", actor);
        Long id = noticeId;
        if (noticeId == null) {
            mapper.insertNotice(row);
            id = row.getLong("noticeId");
        } else if (mapper.updateNotice(noticeId, row, req.version()) == 0) { // version(updated_at) 불일치 → 다른 사용자가 먼저 수정
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        replaceTargets(id, SCOPE_DEPT.equals(req.scope()) ? targets : List.of(), actor);
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_NOTICE, String.valueOf(id), cut(req.title()), id,
                noticeId == null ? HistoryRecorder.MASTER_CREATE : HistoryRecorder.MASTER_UPDATE,
                before == null ? null : "status=" + before.getString("statusCode"),
                "status=" + row.getString("status") + ", scope=" + req.scope() + ", bodyLen=" + body.length(), null);
        CamelHashMap saved = mapper.selectNoticeDetail(id, now).orElseThrow(() -> new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND));
        return new NoticeAdminResponses.SaveResult(id, saved.getString("dispStatus"), saved.getLocalDateTime("version"));
    }

    // ================================================================== ③ 상태 일괄 조치

    /**
     * 메소드명 : changeStatus
     * 하는 일  : 게시종료(END)·숨김(HIDE)·삭제(DELETE)·복구(RESTORE)를 건별 트랜잭션으로 처리한다(부분 성공).
     * @param req 조치 요청
     * @return 건별 결과(성공·실패 건수)
     * @throws BusinessException NTC_011 사유 누락(숨김·삭제)
     * <pre>
     *  [사용처] NoticeAdminController.changeStatus
     *  [3 단계] 건별 트랜잭션: 실패 건만 롤백하고 나머지는 반영한다. 충돌·상태 오류는 건별 결과 코드로 돌려준다.
     * </pre>
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED) // 바깥 트랜잭션 없이 건별 트랜잭션(실패 건만 롤백)
    public NoticeAdminResponses.BulkResult changeStatus(NoticeAdminRequests.StatusChange req) {
        String actor = administratorChecker.requireAdministrator();
        String reason = reasonOf(req.reason(), "HIDE".equals(req.action()) || "DELETE".equals(req.action()));
        List<NoticeAdminResponses.BulkItem> results = new ArrayList<>();
        for (IdVersion item : req.items()) {
            results.add(runOne(item, () -> transactionTemplate.execute(s -> applyStatus(actor, item, req.action(), reason))));
        }
        int success = (int) results.stream().filter(r -> RESULT_SUCCESS.equals(r.result())).count();
        return new NoticeAdminResponses.BulkResult(success, results.size() - success, results);
    }

    // ================================================================== ④ 고정 순서

    /**
     * 메소드명 : savePins
     * 하는 일  : 고정 목록의 순서·해제를 한 트랜잭션으로 저장한다. 한 건이라도 충돌·위반이면 전체 롤백한다.
     * @param req 고정 항목 목록(version 포함)
     * @return 처리 건수
     * @throws BusinessException COM_409, NTC_002, NTC_007, NTC_008
     * <pre>
     *  [사용처] NoticeAdminController.savePins
     *  [3 단계] 시스템 행 잠금으로 동시 고정 경쟁을 직렬화한 뒤 상한(5건)을 다시 센다.
     * </pre>
     */
    @Transactional
    public NoticeAdminResponses.CountResult savePins(NoticeAdminRequests.PinSave req) {
        String actor = administratorChecker.requireAdministrator();
        Set<Integer> orders = new HashSet<>();
        for (NoticeAdminRequests.PinItem item : req.items()) {
            if (YES.equals(item.pinYn()) && (item.pinOrdr() == null || !orders.add(item.pinOrdr()))) {
                throw new BusinessException(NoticeErrorCode.PIN_INVALID); // 순서 누락·중복
            }
        }
        mapper.lockPlatform();
        for (NoticeAdminRequests.PinItem item : req.items()) {
            CamelHashMap cur = mapper.selectNoticeForUpdate(item.id()).orElseThrow(() -> new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND));
            if (YES.equals(item.pinYn()) && !ST_PUBLISHED.equals(cur.getString("statusCode"))) {
                throw new BusinessException(NoticeErrorCode.STATE_INVALID); // 게시된 공지만 고정
            }
            if (mapper.updateNoticePin(item.id(), item.pinYn(), YES.equals(item.pinYn()) ? item.pinOrdr() : null, item.version(), actor) == 0) {
                throw new BusinessException(CommonErrorCode.CONFLICT);
            }
            historyRecorder.recordMasterChange(HistoryRecorder.TARGET_NOTICE, String.valueOf(item.id()), cut(cur.getString("title")), item.id(), "PIN",
                    "pin=" + cur.getString("pinYn") + "/" + cur.getString("pinOrdr"), "pin=" + item.pinYn() + "/" + item.pinOrdr(), null);
        }
        if (mapper.countOverlapPinned(null, DateTimeUtils.now(), null) > NoticeAdminRequests.PIN_MAX) {
            throw new BusinessException(NoticeErrorCode.PIN_LIMIT);
        }
        return new NoticeAdminResponses.CountResult(req.items().size());
    }

    // ================================================================== ⑤ 열람 현황

    /**
     * 메소드명 : getReads
     * 하는 일  : 열람 현황(요약 + 부서별 집계(열람률 낮은 순) + 명단(이름 마스킹))을 조회한다.
     * @param noticeId 공지 ID
     * @param c 명단 조건
     * @return 열람 현황
     */
    public NoticeAdminResponses.ReadView getReads(Long noticeId, NoticeAdminRequests.ReadSearch c) {
        administratorChecker.requireAdministrator();
        CamelHashMap n = mapper.selectNoticeDetail(noticeId, DateTimeUtils.now())
                .orElseThrow(() -> new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND));
        List<Long> deptIds = readDeptIds(noticeId, n.getString("scope"));
        List<NoticeAdminResponses.DeptRead> byDept = mapper.selectReadByDept(noticeId, deptIds).stream()
                .map(r -> new NoticeAdminResponses.DeptRead(r.getString("deptNm"), r.getLong("targetCnt", 0), r.getLong("readCnt", 0),
                        rate(r.getLong("readCnt", 0), r.getLong("targetCnt", 0)))).toList();
        PageResponse<NoticeAdminResponses.Reader> readers = PageResponse.ofLoaded(mapper.countReaders(noticeId, deptIds, c), c,
                () -> mapper.selectReaders(noticeId, deptIds, c, null).stream().map(r -> toReader(r, true)).toList());
        return new NoticeAdminResponses.ReadView(readStat(noticeId, n.getString("scope")), byDept, readers);
    }

    /**
     * 메소드명 : exportReaders
     * 하는 일  : 열람 명단 엑셀. 개인정보 접근 이력(사유 포함)을 먼저 저장하고 성공해야만 실명 명단을 만든다.
     * @param noticeId 공지 ID
     * @param req 조건·사유
     * @param clientIp 접속 IP
     * @return 엑셀 파일
     * @throws BusinessException NTC_012 사유 누락, NTC_013 건수 초과, COM_403 접근 이력 저장 실패
     * <pre>
     *  [사용처] NoticeAdminController.exportReaders
     *  [주의] 사유를 URL 에 남기지 않으려고 POST 로 받는다. 이름은 실명이므로 접근 이력 저장 실패 시 파일을 만들지 않는다.
     * </pre>
     */
    public ExportFile exportReaders(Long noticeId, NoticeAdminRequests.ReadExport req, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        String reason = req.reason() == null ? "" : req.reason().trim();
        if (reason.length() < EXPORT_REASON_MIN || reason.length() > NoticeAdminRequests.REASON_MAX) {
            throw new BusinessException(NoticeErrorCode.EXPORT_REASON_REQUIRED);
        }
        CamelHashMap n = mapper.selectNoticeDetail(noticeId, DateTimeUtils.now())
                .orElseThrow(() -> new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND));
        List<Long> deptIds = readDeptIds(noticeId, n.getString("scope"));
        NoticeAdminRequests.ReadSearch c = new NoticeAdminRequests.ReadSearch();
        c.setReadYn(req.readYn());
        c.setDeptId(req.deptId());
        if (mapper.countReaders(noticeId, deptIds, c) > EXPORT_MAX) {
            throw new BusinessException(NoticeErrorCode.EXPORT_TOO_MANY);
        }
        logRecorder.recordPersonalDataAccess(loginId, LOG_TARGET_TYPE, String.valueOf(noticeId), AccessAction.EXPORT.code(), reason, clientIp);
        List<NoticeAdminResponses.Reader> rows = mapper.selectReaders(noticeId, deptIds, c, EXPORT_MAX).stream().map(r -> toReader(r, false)).toList();
        List<ExcelColumn<NoticeAdminResponses.Reader>> columns = List.of(new ExcelColumn<>("부서", NoticeAdminResponses.Reader::deptNm),
                new ExcelColumn<>("이름", NoticeAdminResponses.Reader::userNmMasked), new ExcelColumn<>("첫 열람일시", NoticeAdminResponses.Reader::firstReadAt));
        return ExcelUtils.toTimestampedExportFile(READ_EXPORT_PREFIX, EXPORT_SHEET, columns, rows);
    }

    // ================================================================== ⑥ 변경 이력

    /**
     * 메소드명 : getHistories
     * 하는 일  : 공지 변경 이력을 최신순으로 조회한다.
     * @param noticeId 공지 ID
     * @param c 페이지 조건
     * @return 이력 페이지
     */
    public PageResponse<NoticeAdminResponses.HistoryItem> getHistories(Long noticeId, PageCondition c) {
        administratorChecker.requireAdministrator();
        return PageResponse.ofLoaded(mapper.countHistories(HistoryRecorder.TARGET_NOTICE, noticeId), c,
                () -> mapper.selectHistories(HistoryRecorder.TARGET_NOTICE, noticeId, c).stream()
                        .map(h -> new NoticeAdminResponses.HistoryItem(h.getLong("changeHisId"), h.getLocalDateTime("createdAt"), h.getString("createdBy"),
                                h.getString("actionCode"), h.getString("beforeVal"), h.getString("afterVal"), h.getString("changeReason"))).toList());
    }

    // ================================================================== 내부: 저장 검증

    /** PUBLISH 전용 검증: 본문, 기간, 부서 공지 대상, 첨부 검사 상태. */
    private void validatePublish(NoticeAdminRequests.NoticeSave req, String body, LocalDateTime from, List<NoticeAdminRequests.Target> targets) {
        if (body.isEmpty()) {
            throw new BusinessException(NoticeErrorCode.BODY_REQUIRED);
        }
        if (req.publishTo() != null && req.publishTo().isBefore(from)) {
            throw new BusinessException(NoticeErrorCode.PERIOD_INVALID);
        }
        if (SCOPE_DEPT.equals(req.scope()) && targets.isEmpty()) {
            throw new BusinessException(NoticeErrorCode.TARGET_REQUIRED);
        }
        if (req.fileGrpId() != null) {
            if (mapper.existsFileGrp(req.fileGrpId()) == 0) {
                throw new BusinessException(NoticeErrorCode.FILE_GROUP_INVALID);
            }
            if (mapper.countBlockedFiles(req.fileGrpId()) > 0) {
                throw new BusinessException(NoticeErrorCode.SCAN_BLOCKED);
            }
        }
    }

    /** 대상 부서가 모두 사용 중인지 확인한다(중복은 이미 제거됨). */
    private void validateDepts(List<NoticeAdminRequests.Target> targets) {
        List<Long> ids = targets.stream().map(NoticeAdminRequests.Target::deptId).toList();
        if (mapper.countActiveDepts(ids) != ids.size()) {
            throw new BusinessException(NoticeErrorCode.DEPT_INVALID);
        }
    }

    /** 고정 상한: 시스템 행을 잠근 뒤 기간이 겹치는 고정 공지가 이미 5건이면 거부한다. */
    private void checkPinLimit(Long selfId, LocalDateTime from, LocalDateTime end) {
        mapper.lockPlatform();
        if (mapper.countOverlapPinned(selfId, from, end) >= NoticeAdminRequests.PIN_MAX) {
            throw new BusinessException(NoticeErrorCode.PIN_LIMIT);
        }
    }

    /** 같은 부서 중복을 합친다(하위 포함 Y 우선). */
    private static List<NoticeAdminRequests.Target> distinctTargets(List<NoticeAdminRequests.Target> src) {
        Map<Long, NoticeAdminRequests.Target> map = new HashMap<>();
        List<Long> order = new ArrayList<>();
        for (NoticeAdminRequests.Target t : src == null ? List.<NoticeAdminRequests.Target>of() : src) {
            String sub = t.includeSubYn() == null ? YES : t.includeSubYn();
            if (!map.containsKey(t.deptId())) {
                order.add(t.deptId());
                map.put(t.deptId(), new NoticeAdminRequests.Target(t.deptId(), sub));
            } else if (YES.equals(sub)) {
                map.put(t.deptId(), new NoticeAdminRequests.Target(t.deptId(), YES));
            }
        }
        return order.stream().map(map::get).toList();
    }

    /** 대상 부서 교체(삭제 후 등록). */
    private void replaceTargets(Long noticeId, List<NoticeAdminRequests.Target> targets, String actor) {
        mapper.deleteNoticeTargets(noticeId);
        for (NoticeAdminRequests.Target t : targets) {
            mapper.insertNoticeTarget(noticeId, t.deptId(), t.includeSubYn(), actor);
        }
    }

    // ================================================================== 내부: 상태 전이

    /** 조치 1건(건별 트랜잭션 안). 전이 표를 벗어나면 NTC_002, version 불일치면 COM_409. */
    private LocalDateTime applyStatus(String actor, IdVersion item, String action, String reason) {
        CamelHashMap cur = mapper.selectNoticeForUpdate(item.id()).orElseThrow(() -> new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND));
        String status = cur.getString("statusCode");
        LocalDateTime now = DateTimeUtils.now();
        LocalDateTime pubFrom = cur.getLocalDateTime("publishFrom");
        boolean scheduled = ST_PUBLISHED.equals(status) && pubFrom != null && pubFrom.isAfter(now);
        String next;
        String prev = null;
        LocalDateTime publishTo = null;
        boolean clearPin = false;
        switch (action) {
            case "END" -> { // 게시중·예약만. 예약은 게시 전 취소(임시로), 게시중은 종료일시를 지금으로
                requireStatus(ST_PUBLISHED.equals(status));
                next = scheduled ? ST_DRAFT : ST_PUBLISHED;
                publishTo = scheduled ? null : now;
                clearPin = true;
            }
            case "HIDE" -> {
                requireStatus(ST_PUBLISHED.equals(status));
                next = ST_HIDDEN;
                prev = status;
                clearPin = true;
            }
            case "DELETE" -> {
                requireStatus(!ST_DELETED.equals(status));
                next = ST_DELETED;
                prev = status;
                clearPin = true;
            }
            case "RESTORE" -> { // 숨김·삭제만. 직전 상태로 복원(없으면 임시)
                requireStatus(ST_HIDDEN.equals(status) || ST_DELETED.equals(status));
                String p = cur.getString("prevStatusCode");
                next = ST_PUBLISHED.equals(p) || ST_DRAFT.equals(p) ? p : ST_DRAFT;
            }
            default -> throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (mapper.updateNoticeStatus(item.id(), next, prev, reason, publishTo, clearPin, item.version(), actor) == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_NOTICE, String.valueOf(item.id()), cut(cur.getString("title")), item.id(), action,
                "status=" + status, "status=" + next, reason);
        return mapper.selectNoticeForUpdate(item.id()).map(r -> r.getLocalDateTime("version")).orElse(null);
    }

    private static void requireStatus(boolean allowed) {
        if (!allowed) {
            throw new BusinessException(NoticeErrorCode.STATE_INVALID);
        }
    }

    /** 건별 실행 결과를 성공·실패 항목으로 바꾼다. 업무 오류는 코드·메시지만 담는다(스택·SQL 미포함). */
    private NoticeAdminResponses.BulkItem runOne(IdVersion item, Supplier<LocalDateTime> task) {
        try {
            return new NoticeAdminResponses.BulkItem(item.id(), RESULT_SUCCESS, null, null, task.get());
        } catch (BusinessException e) {
            return new NoticeAdminResponses.BulkItem(item.id(), RESULT_FAIL, e.getErrorCode().getCode(), e.getErrorCode().getMessage(), null);
        }
    }

    /** 사유 정책: 필수면 5~200자, 아니면 공백은 NULL 로 정리. */
    private static String reasonOf(String reason, boolean required) {
        String text = reason == null ? "" : reason.trim();
        if (required && (text.length() < NoticeAdminRequests.REASON_MIN || text.length() > NoticeAdminRequests.REASON_MAX)) {
            throw new BusinessException(NoticeErrorCode.REASON_REQUIRED);
        }
        return text.isEmpty() ? null : text;
    }

    // ================================================================== 내부: 열람·부서 펼치기

    /** scope=DEPT 면 대상 부서(하위 포함)를 펼친 부서 ID 목록, 전사면 null(전체 사용자). */
    private List<Long> readDeptIds(Long noticeId, String scope) {
        if (!SCOPE_DEPT.equals(scope)) {
            return null;
        }
        List<NoticeAdminRequests.Target> targets = mapper.selectNoticeTargets(noticeId).stream()
                .map(t -> new NoticeAdminRequests.Target(t.getLong("deptId"), t.getString("includeSubYn"))).toList();
        return targets.isEmpty() ? List.of(-1L) : expandDepts(targets); // 대상이 없으면 아무도 포함하지 않는다
    }

    private NoticeAdminResponses.ReadStat readStat(Long noticeId, String scope) {
        List<Long> deptIds = readDeptIds(noticeId, scope);
        long target = mapper.countTargetUsers(deptIds);
        long read = mapper.countReadUsers(noticeId, deptIds);
        return new NoticeAdminResponses.ReadStat(target, read, rate(read, target));
    }

    /** 선택 부서와 그 하위 부서(include_sub=Y)의 ID 를 부모-자식 관계로 펼친다. 순환은 방문 집합으로 끊는다. */
    private List<Long> expandDepts(Collection<NoticeAdminRequests.Target> targets) {
        Map<Long, List<Long>> children = new HashMap<>();
        for (CamelHashMap d : mapper.selectDeptParents()) {
            Long parent = d.getLong("parentId");
            if (parent != null) {
                children.computeIfAbsent(parent, k -> new ArrayList<>()).add(d.getLong("deptId"));
            }
        }
        Set<Long> result = new LinkedHashSet<>();
        for (NoticeAdminRequests.Target t : targets) {
            Deque<Long> queue = new ArrayDeque<>(List.of(t.deptId()));
            while (!queue.isEmpty()) {
                Long id = queue.poll();
                if (result.add(id) && !NO.equals(t.includeSubYn())) {
                    queue.addAll(children.getOrDefault(id, List.of()));
                }
            }
        }
        return new ArrayList<>(result);
    }

    private static Double rate(long read, long target) {
        return target == 0 ? null : Math.round(read * 1000.0 / target) / 10.0;
    }

    private static NoticeAdminResponses.Reader toReader(CamelHashMap r, boolean mask) {
        String name = r.getString("userNm");
        return new NoticeAdminResponses.Reader(r.getString("deptNm"), mask ? MaskingUtils.maskName(name) : name, r.getLocalDateTime("firstReadAt"));
    }

    private static NoticeAdminResponses.NoticeRow toRow(CamelHashMap r) {
        String scope = r.getString("scope");
        int targetCnt = r.getInt("targetCnt", 0);
        String first = r.getString("firstTargetNm");
        String label = SCOPE_ALL.equals(scope) ? "전사" : (first == null ? "부서" : first + (targetCnt > 1 ? "+" + (targetCnt - 1) : ""));
        return new NoticeAdminResponses.NoticeRow(r.getLong("noticeId"), r.getString("title"), r.getString("categoryNm"), r.getString("urgentYn"),
                r.getString("pinYn"), r.getInteger("pinOrdr"), scope, label, r.getLocalDateTime("publishFrom"), r.getLocalDateTime("publishTo"),
                r.getString("statusCode"), r.getString("dispStatus"), r.getLong("fileCnt", 0), r.getLong("readCnt", 0), r.getString("postDeptNm"),
                r.getString("createdBy"), r.getLocalDateTime("updatedAt"), r.getLocalDateTime("version"));
    }

    /** 조회 기간(KST 날짜). 비우면 최근 3개월, 최대 366일. */
    private Period periodOf(NoticeAdminRequests.NoticeSearch c) {
        LocalDate to = c.getTo() == null ? DateTimeUtils.today() : c.getTo();
        LocalDate from = c.getFrom() == null ? to.minusMonths(DEFAULT_MONTHS) : c.getFrom();
        if (!DateTimeUtils.isValidPeriod(from, to, MAX_PERIOD_DAYS)) {
            throw new BusinessException(NoticeErrorCode.PERIOD_RANGE);
        }
        return new Period(DateTimeUtils.startOfDay(from), DateTimeUtils.startOfDay(to.plusDays(1)));
    }

    private record Period(LocalDateTime from, LocalDateTime toExcl) {
    }

    private static String cut(String s) {
        return s == null ? null : (s.length() > CUT ? s.substring(0, CUT) : s);
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 공지 관리 업무 전체. 저장 상태는 4종, 화면 상태는 기간으로 계산한다. 낙관적 잠금은 updated_at.
 * - 데이터 흐름: 요청 → 관리자 확인 → 검증 → (행 잠금) → 조건부 UPDATE → 이력 기록 → 응답. 일괄 조치는 건별 트랜잭션.
 * - 개선점: TODO:[개선안] 알림 발송(notify_yn)과 포털 대상 부서 필터, 본문 HTML 정제기(승인 후 의존성), 부서 공지 담당자 역할 분리.
 * [초보자 핵심 개념]
 * 1) 부분 성공: 한 건이 실패해도 다른 건은 반영한다. 건별 트랜잭션(TransactionTemplate)으로 실패 건만 롤백한다.
 * 2) 행 잠금(FOR UPDATE): 검사와 변경 사이에 다른 사용자가 끼어들지 못하게 해서 상한(5건) 같은 규칙을 지킨다.
 * ============================================================================
 */
