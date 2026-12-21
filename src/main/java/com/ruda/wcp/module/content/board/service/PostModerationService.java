package com.ruda.wcp.module.content.board.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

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
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.content.board.BoardErrorCode;
import com.ruda.wcp.module.content.board.BoardTypes;
import com.ruda.wcp.module.content.board.dto.BoardAdminRequests;
import com.ruda.wcp.module.content.board.dto.BoardAdminRequests.CommentAction;
import com.ruda.wcp.module.content.board.dto.BoardAdminRequests.IdVersion;
import com.ruda.wcp.module.content.board.dto.BoardAdminRequests.PostAction;
import com.ruda.wcp.module.content.board.dto.BoardAdminResponses;
import com.ruda.wcp.module.content.board.mapper.BoardAdminMapper;
import com.ruda.wcp.shared.auth.AdministratorChecker;
import com.ruda.wcp.shared.history.HistoryRecorder;
import com.ruda.wcp.shared.log.AccessAction;
import com.ruda.wcp.shared.log.LogRecorder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.service.PostModerationService
 * 프로그램 목적: 게시판 관리(CSM_BRD_MGT) [게시물·댓글 관리] 탭 처리.
 *  - 목록·요약·상세, 숨김·삭제·복구·승인·반려·고정, 댓글 조치, 작성자 실명 확인, 엑셀
 * 주요 기능 : 1) 건별 트랜잭션 일괄 조치  2) 상태 전이표  3) 작성자 마스킹·실명 확인 로그
 *  - 업무 설명: 일괄 조치는 건별 트랜잭션으로 처리해 부분 성공을 허용한다(건별 결과 반환). 상태 전이는 허용표(next)로만 가능하다.
 *    관리자는 본문을 고치지 않는다(작성자 글 변조 방지). 물리 삭제는 하지 않는다(논리 삭제 DELETED / use_yn=N).
 * -----------------------------------------------------------------------
 * 코딩 순서 : ① 관리자·사유 확인 → ② 건별 행 잠금 → ③ 소관·상태 전이 검증 → ④ 갱신(version) → ⑤ 이력
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.15  WCPS    최초작성 (설계서 SDS-CSM_BRD_MGT v0.1)
 * ============================================================================
 */
@Slf4j
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용. 일괄 조치는 건별 트랜잭션(TransactionTemplate)
public class PostModerationService {

    private static final String NORMAL = "NORMAL";
    private static final String BLIND = "BLIND";
    private static final String PENDING = "PENDING";
    private static final String REJECTED = "REJECTED";
    private static final String DELETED = "DELETED";
    private static final String ANONYMOUS_LABEL = "익명";
    private static final String LOG_TARGET_TYPE = "BOARD_POST_AUTHOR";
    private static final int MAX_PERIOD_DAYS = 366;
    private static final int EXPORT_MAX = 10_000;
    private static final int HISTORY_PAGE = 20;
    private static final String RESULT_SUCCESS = "SUCCESS";
    private static final String RESULT_FAIL = "FAIL";
    private static final String EXPORT_PREFIX = "board-posts";
    private static final String EXPORT_SHEET = "게시물";

    private final BoardAdminMapper boardAdminMapper;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder;
    private final LogRecorder logRecorder;
    private final TransactionTemplate transactionTemplate;

    // ------------------------------------------------------------------ [1~2 단계] 조회

    /**
     * 메소드명 : getPosts
     * 하는 일  : 게시물 목록을 고정글 우선으로 조회한다. 작성자는 서버가 마스킹하고 익명 글은 '익명'으로 내린다.
     * @param condition 게시판·상태·기간·검색어·정렬·페이지
     * @return 게시물 행 목록과 전체 건수
     * @throws BusinessException BRD_011 기간 오류
     * <pre>[사용처] PostAdminController.getPosts</pre>
     */
    public PageResponse<BoardAdminResponses.PostRow> getPosts(BoardAdminRequests.PostSearch condition) {
        administratorChecker.requireAdministrator();
        Period period = period(condition);
        String raw = rawStatus(condition.getStatus());
        return PageResponse.ofLoaded(boardAdminMapper.countPostList(condition, raw, period.from(), period.toExclusive()), condition,
                () -> boardAdminMapper.selectPostList(condition, raw, period.from(), period.toExclusive()).stream().map(PostModerationService::toPostRow).toList());
    }

    /**
     * 메소드명 : getSummary
     * 하는 일  : 상태 칩(게시·승인대기·반려·숨김·삭제) 건수를 한 번에 센다. 목록 조건에서 상태만 뺀다.
     * @param condition 목록과 같은 조건
     * @return 상태별 건수
     * <pre>[사용처] PostAdminController.getSummary</pre>
     */
    public BoardAdminResponses.PostSummary getSummary(BoardAdminRequests.PostSearch condition) {
        administratorChecker.requireAdministrator();
        Period period = period(condition);
        CamelHashMap s = boardAdminMapper.selectPostSummary(condition, period.from(), period.toExclusive()).orElseGet(CamelHashMap::new);
        return new BoardAdminResponses.PostSummary(s.getLong("total", 0L), s.getLong("published", 0L), s.getLong("pending", 0L),
                s.getLong("rejected", 0L), s.getLong("hidden", 0L), s.getLong("deleted", 0L));
    }

    /**
     * 메소드명 : getPost
     * 하는 일  : 게시물 상세(본문 포함)와 최근 조치 이력 20건을 조회한다. 작성자는 마스킹 상태다.
     * [주의] 본문은 정제 HTML 이 아니므로 화면은 textContent 로 출력해야 한다.
     * @param postId 게시물 PK
     * @return 상세 응답
     * @throws BusinessException BRD_001 글 없음
     * <pre>[사용처] PostAdminController.getPost</pre>
     */
    public BoardAdminResponses.PostDetail getPost(Long postId) {
        administratorChecker.requireAdministrator();
        CamelHashMap post = boardAdminMapper.selectPostDetail(postId).orElseThrow(() -> new BusinessException(BoardErrorCode.POST_NOT_FOUND));
        PageCondition page = new PageCondition();
        page.setSize(HISTORY_PAGE);
        List<BoardAdminResponses.HistoryItem> history = boardAdminMapper.selectHistories(HistoryRecorder.TARGET_BOARD_POST, postId, page).stream()
                .map(h -> new BoardAdminResponses.HistoryItem(h.getLong("changeHisId"), h.getLocalDateTime("createdAt"), h.getString("createdBy"),
                        h.getString("actionCode"), h.getString("beforeVal"), h.getString("afterVal"), h.getString("changeReason")))
                .toList();
        return new BoardAdminResponses.PostDetail(toPostRow(post), post.getString("body"), post.getString("modReason"), post.getString("modBy"),
                post.getLocalDateTime("modAt"), history);
    }

    /**
     * 메소드명 : getComments
     * 하는 일  : 게시물의 댓글을 등록순으로 페이징 조회한다. 작성자는 마스킹한다.
     * @param postId 게시물 PK
     * @param includeDeleted 삭제 댓글 포함 여부
     * @param condition 페이지 조건
     * @return 댓글 목록
     * <pre>[사용처] PostAdminController.getComments</pre>
     */
    public PageResponse<BoardAdminResponses.CommentRow> getComments(Long postId, boolean includeDeleted, PageCondition condition) {
        administratorChecker.requireAdministrator();
        if (boardAdminMapper.selectPostDetail(postId).isEmpty()) {
            throw new BusinessException(BoardErrorCode.POST_NOT_FOUND);
        }
        return PageResponse.ofLoaded(boardAdminMapper.countCommentList(postId, includeDeleted), condition,
                () -> boardAdminMapper.selectCommentList(postId, includeDeleted, condition).stream().map(PostModerationService::toCommentRow).toList());
    }

    /**
     * 메소드명 : exportPosts
     * 하는 일  : 현재 조건의 게시물 엑셀을 만든다. 최대 10,000건, 본문 제외, 작성자 마스킹(실명 엑셀 없음).
     * @param condition 목록과 같은 조건
     * @return 파일명과 xlsx 바이트
     * @throws BusinessException BRD_012 건수 초과
     * <pre>[사용처] PostAdminController.exportPosts</pre>
     */
    public ExportFile exportPosts(BoardAdminRequests.PostSearch condition) {
        administratorChecker.requireAdministrator();
        Period period = period(condition);
        String raw = rawStatus(condition.getStatus());
        if (boardAdminMapper.countPostList(condition, raw, period.from(), period.toExclusive()) > EXPORT_MAX) {
            throw new BusinessException(BoardErrorCode.EXPORT_TOO_MANY);
        }
        List<BoardAdminResponses.PostRow> rows = boardAdminMapper.selectPostExport(condition, raw, period.from(), period.toExclusive(), EXPORT_MAX).stream()
                .map(PostModerationService::toPostRow).toList();
        List<ExcelColumn<BoardAdminResponses.PostRow>> columns = List.of(
                new ExcelColumn<>("번호", BoardAdminResponses.PostRow::postId), new ExcelColumn<>("게시판", BoardAdminResponses.PostRow::boardNm),
                new ExcelColumn<>("말머리", BoardAdminResponses.PostRow::categoryName), new ExcelColumn<>("제목", BoardAdminResponses.PostRow::title),
                new ExcelColumn<>("작성자", BoardAdminResponses.PostRow::authorMasked), new ExcelColumn<>("작성일", BoardAdminResponses.PostRow::createdAt),
                new ExcelColumn<>("조회", BoardAdminResponses.PostRow::viewCnt), new ExcelColumn<>("댓글", BoardAdminResponses.PostRow::cmtCnt),
                new ExcelColumn<>("첨부", BoardAdminResponses.PostRow::fileCnt), new ExcelColumn<>("상태", BoardAdminResponses.PostRow::dispStatus));
        return ExcelUtils.toTimestampedExportFile(EXPORT_PREFIX, EXPORT_SHEET, columns, rows);
    }

    // ------------------------------------------------------------------ [3 단계] 조치

    /**
     * 메소드명 : changePosts
     * 하는 일  : 게시물 일괄 조치. 건별 트랜잭션으로 처리해 일부 실패해도 나머지는 반영하고 건별 결과를 돌려준다.
     *            사유 정책(HIDE·DELETE·REJECT 필수)은 시작 전에 한 번만 검증한다.
     * @throws BusinessException BRD_007(사유), COM_403
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED) // 바깥 트랜잭션 없이 건별 트랜잭션
    public BoardAdminResponses.BulkResult changePosts(BoardAdminRequests.PostStatus request) {
        String actor = administratorChecker.requireAdministrator();
        PostAction action = request.action();
        String reason = reasonOf(request.reason(), action == PostAction.HIDE || action == PostAction.DELETE || action == PostAction.REJECT);
        List<BoardAdminResponses.BulkItem> results = new ArrayList<>();
        for (IdVersion item : request.items()) {
            results.add(runOne(item, () -> transactionTemplate.execute(status -> applyPost(actor, item, action, reason))));
        }
        return summarize(results);
    }

    /**
     * 메소드명 : changeComments
     * 하는 일  : 댓글 일괄 조치(숨김·숨김해제·삭제·복구). 게시물과 같이 건별 트랜잭션으로 부분 성공을 허용한다. [3 단계]
     * @param request 조치·사유·대상(id, version)
     * @return 건별 결과
     * @throws BusinessException BRD_007 사유 오류
     * <pre>[사용처] PostAdminController.changeComments</pre>
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public BoardAdminResponses.BulkResult changeComments(BoardAdminRequests.CommentStatus request) {
        String actor = administratorChecker.requireAdministrator();
        CommentAction action = request.action();
        String reason = reasonOf(request.reason(), action == CommentAction.HIDE || action == CommentAction.DELETE);
        List<BoardAdminResponses.BulkItem> results = new ArrayList<>();
        for (IdVersion item : request.items()) {
            results.add(runOne(item, () -> transactionTemplate.execute(status -> applyComment(actor, item, action, reason))));
        }
        return summarize(results);
    }

    /**
     * 메소드명 : unmask
     * 하는 일  : 작성자 실명 확인. 개인정보 접근 이력(사유 포함) 저장에 성공해야만 실명을 조회해 돌려준다(저장 실패 시 403).
     */
    public BoardAdminResponses.AuthorUnmask unmask(Long postId, String reason, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        String text = reasonOf(reason, true);
        if (boardAdminMapper.selectPostDetail(postId).isEmpty()) {
            throw new BusinessException(BoardErrorCode.POST_NOT_FOUND);
        }
        logRecorder.recordPersonalDataAccess(loginId, LOG_TARGET_TYPE, String.valueOf(postId), AccessAction.VIEW.code(), text, clientIp);
        CamelHashMap author = boardAdminMapper.selectAuthorForUnmask(postId).orElseThrow(() -> new BusinessException(BoardErrorCode.POST_NOT_FOUND));
        return new BoardAdminResponses.AuthorUnmask(author.getString("authorNm"), author.getString("deptNm"));
    }

    // ------------------------------------------------------------------ 내부: 건별 처리

    /** 게시물 1건 조치(건별 트랜잭션 안). 규칙 위반은 BusinessException 으로 던져 그 건만 롤백한다. */
    private LocalDateTime applyPost(String actor, IdVersion item, PostAction action, String reason) {
        CamelHashMap cur = boardAdminMapper.selectPostForUpdate(item.id()).orElseThrow(() -> new BusinessException(BoardErrorCode.POST_NOT_FOUND));
        if (!BoardTypes.ADMIN_MANAGED.contains(cur.getString("boardTypeCode"))) {
            throw new BusinessException(BoardErrorCode.OWNER_OTHER_SCREEN); // 공지·FAQ·자료실 글은 전용 화면 소관
        }
        if (!Objects.equals(item.version(), cur.getLocalDateTime("version"))) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        String status = cur.getString("postStatusCode");
        int updated;
        String after;
        if (action == PostAction.PIN || action == PostAction.UNPIN) {
            boolean pin = action == PostAction.PIN;
            if (!NORMAL.equals(status) || pin == YesNo.Y.equals(cur.getString("topYn"))) {
                throw new BusinessException(BoardErrorCode.STATE_INVALID);
            }
            if (pin) {
                requirePinRoom(cur.getLong("boardId"));
            }
            updated = boardAdminMapper.updatePostPin(item.id(), pin ? YesNo.Y : YesNo.N, reason, item.version(), actor);
            after = pin ? "top=Y" : "top=N";
        } else {
            String[] next = nextStatus(status, cur.getString("prevStatusCode"), action); // [새 상태, 직전 상태]
            updated = boardAdminMapper.updatePostStatus(item.id(), next[0], next[1], reason, item.version(), actor);
            after = next[0];
        }
        if (updated == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_BOARD_POST, String.valueOf(item.id()), cut(cur.getString("title")), item.id(),
                action.name(), status, after, reason);
        return boardAdminMapper.selectPostForUpdate(item.id()).map(r -> r.getLocalDateTime("version")).orElse(null);
    }

    /** 상태 전이표. 허용되지 않으면 BRD_004. 반환: [새 상태, 직전 상태(복구용)]. */
    private static String[] nextStatus(String status, String prev, PostAction action) {
        String restore = prev == null ? NORMAL : prev;
        return switch (action) {
            case HIDE -> require(NORMAL.equals(status), BLIND, NORMAL);
            case UNHIDE -> require(BLIND.equals(status), restore, null);
            case DELETE -> require(!DELETED.equals(status), DELETED, status);
            case RESTORE -> require(DELETED.equals(status), restore, null);
            case APPROVE -> require(PENDING.equals(status), NORMAL, null);
            case REJECT -> require(PENDING.equals(status), REJECTED, null);
            case PIN, UNPIN -> throw new BusinessException(BoardErrorCode.STATE_INVALID); // 고정은 별도 경로
        };
    }

    private static String[] require(boolean allowed, String newStatus, String prevStatus) {
        if (!allowed) {
            throw new BusinessException(BoardErrorCode.STATE_INVALID);
        }
        return new String[] {newStatus, prevStatus};
    }

    /** 고정 상한: 게시판 행을 잠근 뒤 현재 고정 수를 세어 판정한다(동시 고정 경합 방지). */
    private void requirePinRoom(Long boardId) {
        CamelHashMap board = boardAdminMapper.selectBoardForUpdate(boardId).orElseThrow(() -> new BusinessException(BoardErrorCode.BOARD_NOT_FOUND));
        Integer max = board.getInteger("pinMax");
        if (!YesNo.Y.equals(board.getString("pinAllowYn")) || max == null || boardAdminMapper.countPinned(boardId) >= max) {
            throw new BusinessException(BoardErrorCode.PIN_LIMIT);
        }
    }

    /** 댓글 1건 조치(건별 트랜잭션 안). */
    private LocalDateTime applyComment(String actor, IdVersion item, CommentAction action, String reason) {
        CamelHashMap cur = boardAdminMapper.selectCommentForUpdate(item.id()).orElseThrow(() -> new BusinessException(BoardErrorCode.COMMENT_NOT_FOUND));
        if (!BoardTypes.ADMIN_MANAGED.contains(cur.getString("boardTypeCode"))) {
            throw new BusinessException(BoardErrorCode.OWNER_OTHER_SCREEN);
        }
        if (!Objects.equals(item.version(), cur.getLocalDateTime("version"))) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        boolean hidden = YesNo.Y.equals(cur.getString("hideYn"));
        boolean deleted = YesNo.N.equals(cur.getString("useYn"));
        boolean allowed = switch (action) {
            case HIDE -> !hidden && !deleted;
            case UNHIDE -> hidden && !deleted;
            case DELETE -> !deleted;
            case RESTORE -> deleted;
        };
        if (!allowed) {
            throw new BusinessException(BoardErrorCode.STATE_INVALID);
        }
        String hideYn = switch (action) {
            case HIDE -> YesNo.Y;
            case UNHIDE -> YesNo.N;
            default -> cur.getString("hideYn");
        };
        String useYn = action == CommentAction.DELETE ? YesNo.N : action == CommentAction.RESTORE ? YesNo.Y : cur.getString("useYn");
        if (boardAdminMapper.updateCommentState(item.id(), hideYn, useYn, reason, item.version(), actor) == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_BOARD_CMT, String.valueOf(item.id()), null, item.id(), action.name(),
                "hide=" + cur.getString("hideYn") + ", use=" + cur.getString("useYn"), "hide=" + hideYn + ", use=" + useYn, reason);
        return boardAdminMapper.selectCommentForUpdate(item.id()).map(r -> r.getLocalDateTime("version")).orElse(null);
    }

    /** 건별 실행 결과를 성공·실패 항목으로 바꾼다. 업무 오류는 코드·메시지만 담고 스택·SQL 은 담지 않는다. */
    private BoardAdminResponses.BulkItem runOne(IdVersion item, java.util.function.Supplier<LocalDateTime> task) {
        try {
            return new BoardAdminResponses.BulkItem(item.id(), RESULT_SUCCESS, null, null, task.get());
        } catch (BusinessException e) {
            return new BoardAdminResponses.BulkItem(item.id(), RESULT_FAIL, e.getErrorCode().getCode(), e.getErrorCode().getMessage(), null);
        }
    }

    private static BoardAdminResponses.BulkResult summarize(List<BoardAdminResponses.BulkItem> results) {
        int success = (int) results.stream().filter(r -> RESULT_SUCCESS.equals(r.result())).count();
        return new BoardAdminResponses.BulkResult(success, results.size() - success, results);
    }

    /** 사유 정책: 필수면 10~200자, 아니면 공백은 NULL 로 정리. */
    private static String reasonOf(String reason, boolean required) {
        String text = reason == null ? "" : reason.trim();
        if (required && (text.length() < BoardAdminRequests.REASON_MIN || text.length() > BoardAdminRequests.REASON_MAX)) {
            throw new BusinessException(BoardErrorCode.REASON_REQUIRED);
        }
        return text.isEmpty() ? null : text;
    }

    // ------------------------------------------------------------------ 내부: 조건·변환

    private record Period(LocalDateTime from, LocalDateTime toExclusive) {
    }

    /**
     * 작성기간(KST 날짜): 비우면 최근 1개월, 시작 ≤ 종료, 최대 366일.
     * DB 시각이 KST 라 변환 없이 [시작일 0시, 종료일 다음날 0시) 로 쓴다. [확인 필요] 운영 DB 시간대
     */
    private static Period period(BoardAdminRequests.PostSearch c) {
        LocalDate to = c.getTo() == null ? DateTimeUtils.today() : c.getTo();
        LocalDate from = c.getFrom() == null ? to.minusMonths(1) : c.getFrom();
        if (!DateTimeUtils.isValidPeriod(from, to, MAX_PERIOD_DAYS)) {
            throw new BusinessException(BoardErrorCode.PERIOD_INVALID);
        }
        return new Period(DateTimeUtils.startOfDay(from), DateTimeUtils.startOfDay(to.plusDays(1)));
    }

    /** 화면 상태값 → 저장 상태값(PUBLISHED=NORMAL, HIDDEN=BLIND). null 이면 전체. */
    private static String rawStatus(String status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case "PUBLISHED" -> NORMAL;
            case "HIDDEN" -> BLIND;
            default -> status;
        };
    }

    private static String dispStatus(String raw) {
        return switch (raw == null ? "" : raw) {
            case NORMAL -> "PUBLISHED";
            case BLIND -> "HIDDEN";
            default -> raw;
        };
    }

    private static String maskAuthor(String anonYn, String name) {
        return YesNo.Y.equals(anonYn) ? ANONYMOUS_LABEL : MaskingUtils.maskName(name);
    }

    private static String cut(String value) {
        return value == null || value.length() <= 200 ? value : value.substring(0, 200);
    }

    private static BoardAdminResponses.PostRow toPostRow(CamelHashMap r) {
        return new BoardAdminResponses.PostRow(r.getLong("postId"), r.getLong("boardId"), r.getString("boardNm"), r.getString("categoryName"),
                r.getString("title"), maskAuthor(r.getString("anonYn"), r.getString("authorName")), r.getString("authorDeptNm"), r.getString("postDeptNm"),
                r.getString("anonYn"), r.getString("topFixedYn"), r.getLocalDateTime("createdAt"), r.getInt("viewCnt", 0), r.getLong("cmtCnt", 0L),
                r.getLong("fileCnt", 0L), r.getString("postStatusCode"), dispStatus(r.getString("postStatusCode")), r.getLocalDateTime("version"));
    }

    private static BoardAdminResponses.CommentRow toCommentRow(CamelHashMap r) {
        boolean deleted = YesNo.N.equals(r.getString("useYn"));
        boolean hidden = YesNo.Y.equals(r.getString("hideYn"));
        return new BoardAdminResponses.CommentRow(r.getLong("commentId"), r.getLong("postId"), MaskingUtils.maskName(r.getString("authorName")),
                r.getString("content"), r.getString("hideYn"), r.getString("useYn"), deleted ? DELETED : hidden ? "HIDDEN" : "PUBLISHED",
                r.getLocalDateTime("createdAt"), r.getLocalDateTime("version"));
    }
}

/* ============================================================================
 * [코드 리뷰] 게시물·댓글 조치 서비스.
 * - 데이터 흐름: Controller → 관리자·사유 → (건별 트랜잭션) 행 잠금 → 소관·전이표·version → UPDATE → tb_master_change_his.
 * - 보안 관련: 관리자 전용, 작성자 마스킹(익명 '익명'), 실명 확인은 사유 로그 저장 성공 후에만,
 *   엑셀 마스킹·본문 제외, 이력에 본문 미포함 → Sonar·ZAP 점검 대상.
 * - TODO:[개선안] 작성자 알림(웹 알림 발송 API 필요), 게시판 운영 담당자(manage_yn) 범위 제한, 포털 노출 규칙을 tb_board_author 로 전환.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 건별 트랜잭션: 일괄 처리에서 한 건이 실패해도 앞서 성공한 건이 취소되지 않도록 건마다 따로 커밋한다(부분 성공).
 * 2) 상태 전이표: "어떤 상태에서 어떤 조치가 가능한가"를 한 곳(nextStatus)에 모아 화면·서버가 같은 규칙을 지키게 한다.
 * ============================================================================
 */
