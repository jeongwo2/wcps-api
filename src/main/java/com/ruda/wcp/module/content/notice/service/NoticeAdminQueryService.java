package com.ruda.wcp.module.content.notice.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.response.ExportFile;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.ExcelUtils;
import com.ruda.wcp.global.util.ExcelUtils.ExcelColumn;
import com.ruda.wcp.module.content.notice.NoticeErrorCode;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminRequests;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminResponses;
import com.ruda.wcp.module.content.notice.mapper.NoticeAdminMapper;
import com.ruda.wcp.shared.auth.AdministratorChecker;
import com.ruda.wcp.shared.history.HistoryRecorder;

import lombok.RequiredArgsConstructor;

import static com.ruda.wcp.module.content.notice.NoticeCodes.EXPORT_MAX;
import static com.ruda.wcp.module.content.notice.NoticeCodes.EXPORT_SHEET;
import static com.ruda.wcp.module.content.notice.NoticeCodes.SCOPE_ALL;
import static com.ruda.wcp.module.content.notice.NoticeCodes.ST_PUBLISHED;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.service.NoticeAdminQueryService
 * 프로그램 목적: 공지 관리 조회(목록·요약·상세·대상 수·엑셀·이력)
 *  - 업무 설명: 관리자(최고관리자)만 접근한다. 기간 기본값은 최근 3개월이며 최대 366일이다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 목록·요약·상세  2) 대상 인원 수  3) 목록 엑셀  4) 변경 이력
 * 코딩 순서 : ① 목록·요약 ② 상세 ③ 대상 수 ④ 엑셀 ⑤ 이력
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * 2026.12.15  WCPS    최초작성 (설계서 SDS-CSM_NOTI_MGT)
 * 2026.12.22  WCPS    NoticeAdminService(626줄)를 책임별로 분리 — 동작·API 변경 없음
 * ============================================================================
 */

@Service // 업무 로직 Bean 등록
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용. 쓰기 메서드만 @Transactional
public class NoticeAdminQueryService {

    private static final String EXPORT_PREFIX = "공지사항";
    private static final int MAX_PERIOD_DAYS = 366;
    private static final int DEFAULT_MONTHS = 3;

    private final NoticeAdminMapper mapper;
    private final AdministratorChecker administratorChecker;
    private final NoticeDeptExpander deptExpander;
    private final NoticeReadService readService;

    // ================================================================== 조회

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
                () -> mapper.selectNoticeList(c, now, period.from(), period.toExcl()).stream().map(NoticeAdminResponses.NoticeRow::from).toList());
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
        NoticeAdminResponses.ReadStat stat = started ? readService.readStat(noticeId, d.getString("scope")) : null;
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
        return new NoticeAdminResponses.TargetCount(mapper.countTargetUsers(deptExpander.expandDepts(targets)), deptIds.size());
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
                .map(NoticeAdminResponses.NoticeRow::from).toList();
        List<ExcelColumn<NoticeAdminResponses.NoticeRow>> columns = List.of(
                new ExcelColumn<>("번호", NoticeAdminResponses.NoticeRow::noticeId), new ExcelColumn<>("제목", NoticeAdminResponses.NoticeRow::title),
                new ExcelColumn<>("구분", NoticeAdminResponses.NoticeRow::categoryNm), new ExcelColumn<>("공개대상", NoticeAdminResponses.NoticeRow::targetLabel),
                new ExcelColumn<>("게시시작", NoticeAdminResponses.NoticeRow::publishFrom), new ExcelColumn<>("게시종료", NoticeAdminResponses.NoticeRow::publishTo),
                new ExcelColumn<>("고정", NoticeAdminResponses.NoticeRow::pinOrdr), new ExcelColumn<>("상태", NoticeAdminResponses.NoticeRow::dispStatus),
                new ExcelColumn<>("첨부", NoticeAdminResponses.NoticeRow::fileCnt), new ExcelColumn<>("열람", NoticeAdminResponses.NoticeRow::readCnt),
                new ExcelColumn<>("게시부서", NoticeAdminResponses.NoticeRow::postDeptNm));
        return ExcelUtils.toTimestampedExportFile(EXPORT_PREFIX, EXPORT_SHEET, columns, rows);
    }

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

    // ================================================================== 내부: 조건·기간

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
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 공지 관리 조회 전용 업무.
 * - 데이터 흐름: 요청 → 관리자 확인 → 기간 검증 → 조회 → 응답 변환(NoticeRow.from)
 * - 개선점: TODO:[개선안] 상태 문자열·액션 문자열을 enum 으로 전환(후속 단계).
 * [초보자 핵심 개념]
 * 1) 조회 전용 트랜잭션: readOnly 로 불필요한 쓰기 준비를 줄인다.
 * 2) 기간 상한: 대량 조회·엑셀을 막기 위해 기간(366일)과 건수(10,000건)를 제한한다.
 * ============================================================================
 */
