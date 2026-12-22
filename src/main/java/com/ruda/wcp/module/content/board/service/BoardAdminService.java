package com.ruda.wcp.module.content.board.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.StringUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.content.board.BoardErrorCode;
import com.ruda.wcp.module.content.board.BoardTypes;
import com.ruda.wcp.module.content.board.dto.BoardAdminRequests;
import com.ruda.wcp.module.content.board.dto.BoardAdminRequests.Author;
import com.ruda.wcp.module.content.board.dto.BoardAdminRequests.BoardSave;
import com.ruda.wcp.module.content.board.dto.BoardAdminResponses;
import com.ruda.wcp.module.content.board.mapper.BoardAdminMapper;
import com.ruda.wcp.shared.auth.AdministratorChecker;
import com.ruda.wcp.shared.history.HistoryRecorder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.service.BoardAdminService
 * 프로그램 목적: 게시판 관리(CSM_BRD_MGT) [게시판 설정] 탭 - 게시판 등록·수정·사용중지, 역할별 권한 일괄 교체, 순서 저장, 변경 이력
 *  - 업무 설명: 게시판은 물리 삭제하지 않는다(use_yn=N). 코드는 등록 후 바꿀 수 없고, 글이 있으면 유형을 바꿀 수 없다.
 *    낙관적 잠금은 tb_board.updated_at(version)을 쓰며 저장 직전 행을 FOR UPDATE 로 잠가 직렬화한다.
 * -----------------------------------------------------------------------
 * 코딩 순서 : ① 관리자 확인 → ② 행 잠금·version 확인 → ③ 규칙 검증 → ④ 반영 → ⑤ 변경 이력
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.15  WCPS    최초작성 (설계서 SDS-CSM_BRD_MGT v0.1)
 * ============================================================================
 */
@Slf4j
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class BoardAdminService {

    private static final String ACTION_CREATE = "CREATE";
    private static final String ACTION_UPDATE = "UPDATE";
    private static final String ACTION_AUTHOR = "AUTHOR";
    private static final String ACTION_SORT = "SORT";
    private static final int DEFAULT_PIN_MAX = 3;
    private static final int HISTORY_VALUE_MAX = 500;

    private final BoardAdminMapper boardAdminMapper;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder;

    // ------------------------------------------------------------------ [1~2 단계] 조회

    /**
     * 메소드명 : getBoards
     * 하는 일  : 게시판 목록을 정렬순서로 페이징 조회한다. [1 단계] 단순 조회
     * @param condition 유형·범위·사용여부·검색어·페이지
     * @return 게시판 행 목록과 전체 건수
     * <pre>[사용처] BoardAdminController.getBoards</pre>
     */
    public PageResponse<BoardAdminResponses.BoardRow> getBoards(BoardAdminRequests.BoardSearch condition) {
        administratorChecker.requireAdministrator();
        return PageResponse.ofLoaded(boardAdminMapper.countBoardList(condition), condition,
                () -> boardAdminMapper.selectBoardList(condition).stream().map(BoardAdminService::toRow).toList());
    }

    /**
     * 메소드명 : getBoard
     * 하는 일  : 게시판 설정 상세를 글 수·고정 수와 함께 조회한다. 다른 화면 소관 유형이면 ownerScreen 에 화면ID 를 담는다.
     * @param boardId 게시판 PK
     * @return 상세 응답(version 포함)
     * @throws BusinessException BRD_009 게시판 없음
     * <pre>[사용처] BoardAdminController.getBoard</pre>
     */
    public BoardAdminResponses.BoardDetail getBoard(Long boardId) {
        administratorChecker.requireAdministrator();
        return toDetail(findDetail(boardId));
    }

    /**
     * 메소드명 : getAuthors
     * 하는 일  : 게시판의 역할별 권한 목록을 조회한다. [1 단계] 단순 조회
     * @param boardId 게시판 PK
     * @return 권한 행 목록
     * <pre>[사용처] BoardAdminController.getAuthors</pre>
     */
    public List<BoardAdminResponses.AuthorRow> getAuthors(Long boardId) {
        administratorChecker.requireAdministrator();
        findDetail(boardId);
        return boardAdminMapper.selectBoardAuthors(boardId).stream().map(BoardAdminService::toAuthorRow).toList();
    }

    /**
     * 메소드명 : checkCode
     * 하는 일  : 게시판 코드 중복 여부를 미리 알려 준다. 최종 판정은 DB 유니크 제약이다(동시 등록 경합 대비).
     * @param code 게시판 코드
     * @return 사용 가능 여부
     * <pre>[사용처] BoardAdminController.checkCode</pre>
     */
    public BoardAdminResponses.CodeCheck checkCode(String code) {
        administratorChecker.requireAdministrator();
        boolean exists = boardAdminMapper.existsBoardCode(code) > 0;
        return new BoardAdminResponses.CodeCheck(!exists, exists ? "DUPLICATE" : null);
    }

    /**
     * 메소드명 : getHistories
     * 하는 일  : 게시판 설정 변경 이력(tb_master_change_his, 대상 BOARD)을 최신순으로 조회한다.
     * @param boardId 게시판 PK
     * @param condition 페이지 조건
     * @return 이력 목록
     * <pre>[사용처] BoardAdminController.getHistories</pre>
     */
    public PageResponse<BoardAdminResponses.HistoryItem> getHistories(Long boardId, PageCondition condition) {
        administratorChecker.requireAdministrator();
        findDetail(boardId);
        return PageResponse.ofLoaded(boardAdminMapper.countHistories(HistoryRecorder.TARGET_BOARD, boardId), condition,
                () -> boardAdminMapper.selectHistories(HistoryRecorder.TARGET_BOARD, boardId, condition).stream().map(BoardAdminService::toHistory).toList());
    }

    // ------------------------------------------------------------------ [3 단계] 저장

    /**
     * 메소드명 : createBoard
     * 하는 일  : 게시판과 기본 권한을 한 트랜잭션으로 등록한다.
     *            코드 중복은 사전 조회와 유니크 제약 위반 두 곳에서 BRD_002 로 바꾼다.
     * @throws BusinessException BRD_002, BRD_008, BRD_013, BRD_014, BRD_015
     */
    @Transactional
    public BoardAdminResponses.SaveResult createBoard(BoardSave request) {
        String actor = administratorChecker.requireAdministrator();
        BoardSave normalized = normalize(request);
        requireKnownType(normalized);
        List<Author> authors = validateAuthors(normalized.authors(), normalized.forceEmptyYn());
        if (boardAdminMapper.existsBoardCode(normalized.boardCode()) > 0) {
            throw new BusinessException(BoardErrorCode.CODE_DUPLICATE);
        }
        try {
            boardAdminMapper.insertBoard(normalized, boardAdminMapper.selectNextSortOrdr(), actor);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(BoardErrorCode.CODE_DUPLICATE); // 동시 등록 경합: DB 오류 문구는 노출하지 않는다
        }
        Long boardId = boardAdminMapper.selectBoardIdByCode(normalized.boardCode());
        replaceAuthors(boardId, authors, actor);
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_BOARD, normalized.boardCode(), normalized.boardNm(), boardId, ACTION_CREATE, null,
                org.apache.commons.lang3.StringUtils.truncate("유형=" + normalized.boardTypeCode() + ", 공개=" + normalized.scopeTypeCode() + ", 권한 " + authors.size() + "건", HISTORY_VALUE_MAX), null);
        log.info("[게시판] 등록: boardId={}", boardId);
        return new BoardAdminResponses.SaveResult(boardId, findDetail(boardId).getLocalDateTime("version"));
    }

    /**
     * 메소드명 : updateBoard
     * 하는 일  : 게시판 설정을 수정한다. authors 가 있으면 권한도 함께 교체한다.
     *            [1] 행 잠금·version [2] 코드 불변·유형 잠금·고정 상한 검증 [3] 수정 [4] 권한 교체 [5] 이력
     * @throws BusinessException BRD_003, BRD_009, BRD_016, COM_409(동시 수정) 등
     */
    @Transactional
    public BoardAdminResponses.SaveResult updateBoard(Long boardId, BoardSave request) {
        String actor = administratorChecker.requireAdministrator();
        if (request.version() == null) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        BoardSave normalized = normalize(request);
        requireKnownType(normalized);
        CamelHashMap current = lockBoard(boardId, request.version());
        if (!current.getString("boardCode").equals(normalized.boardCode())) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT); // 코드는 포털 URL·통계 키라 변경 불가
        }
        if (!current.getString("boardTypeCode").equals(normalized.boardTypeCode()) && boardAdminMapper.countBoardPosts(boardId) > 0) {
            throw new BusinessException(BoardErrorCode.TYPE_LOCKED);
        }
        if (YesNo.Y.equals(normalized.pinAllowYn()) && normalized.pinMax() < boardAdminMapper.countPinned(boardId)) {
            throw new BusinessException(BoardErrorCode.PIN_MAX_BELOW);
        }
        List<Author> authors = normalized.authors() == null ? null : validateAuthors(normalized.authors(), normalized.forceEmptyYn());
        if (boardAdminMapper.updateBoard(boardId, normalized, request.version(), actor) == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        if (authors != null) {
            replaceAuthors(boardId, authors, actor);
        }
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_BOARD, normalized.boardCode(), normalized.boardNm(), boardId, ACTION_UPDATE,
                org.apache.commons.lang3.StringUtils.truncate(describe(current), HISTORY_VALUE_MAX), org.apache.commons.lang3.StringUtils.truncate(describe(normalized), HISTORY_VALUE_MAX), null);
        log.info("[게시판] 수정: boardId={}", boardId);
        return new BoardAdminResponses.SaveResult(boardId, findDetail(boardId).getLocalDateTime("version"));
    }

    /**
     * 메소드명 : saveAuthors
     * 하는 일  : 권한만 일괄 교체한다. 행 잠금·version 확인 후 DELETE→INSERT 하고 touchBoard 로 버전을 올린다.
     *            빈 목록은 force_empty_yn=Y 확인이 있어야 한다. [3 단계] 핵심 로직
     * @param boardId 게시판 PK
     * @param request 권한 목록과 board_version
     * @return 저장 건수와 새 version
     * @throws BusinessException BRD_008, BRD_013, BRD_015, COM_409
     * <pre>[사용처] BoardAdminController.saveAuthors</pre>
     */
    @Transactional
    public BoardAdminResponses.AuthorsResult saveAuthors(Long boardId, BoardAdminRequests.AuthorsSave request) {
        String actor = administratorChecker.requireAdministrator();
        CamelHashMap current = lockBoard(boardId, request.boardVersion());
        List<Author> authors = validateAuthors(request.authors(), request.forceEmptyYn());
        String before = authorSummary(boardAdminMapper.selectBoardAuthors(boardId));
        replaceAuthors(boardId, authors, actor);
        if (boardAdminMapper.touchBoard(boardId, request.boardVersion(), actor) == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_BOARD, current.getString("boardCode"), current.getString("boardNm"), boardId,
                ACTION_AUTHOR, org.apache.commons.lang3.StringUtils.truncate(before, HISTORY_VALUE_MAX), org.apache.commons.lang3.StringUtils.truncate(authorSummary(boardAdminMapper.selectBoardAuthors(boardId)), HISTORY_VALUE_MAX), null);
        return new BoardAdminResponses.AuthorsResult(authors.size(), findDetail(boardId).getLocalDateTime("version"));
    }

    /**
     * 메소드명 : saveSort
     * 하는 일  : 게시판 순서를 저장한다. 한 건이라도 충돌하면 예외로 전체 롤백한다(부분 저장 없음).
     * @param request 게시판별 sort_ordr 와 version
     * @return 저장 건수
     * @throws BusinessException COM_400 중복 id, COM_409 충돌
     * <pre>[사용처] BoardAdminController.saveSort</pre>
     */
    @Transactional
    public BoardAdminResponses.CountResult saveSort(BoardAdminRequests.SortSave request) {
        String actor = administratorChecker.requireAdministrator();
        Set<Long> seen = new HashSet<>();
        for (BoardAdminRequests.SortItem item : request.items()) {
            if (!seen.add(item.id())) {
                throw new BusinessException(CommonErrorCode.INVALID_INPUT);
            }
            if (boardAdminMapper.updateBoardSort(item.id(), item.sortOrdr(), item.version(), actor) == 0) {
                throw new BusinessException(CommonErrorCode.CONFLICT);
            }
            historyRecorder.recordMasterChange(HistoryRecorder.TARGET_BOARD, String.valueOf(item.id()), null, item.id(), ACTION_SORT, null,
                    "sort_ordr=" + item.sortOrdr(), null);
        }
        return new BoardAdminResponses.CountResult(request.items().size());
    }

    // ------------------------------------------------------------------ 내부

    private CamelHashMap findDetail(Long boardId) {
        return boardAdminMapper.selectBoardDetail(boardId).orElseThrow(() -> new BusinessException(BoardErrorCode.BOARD_NOT_FOUND));
    }

    /** 행 잠금 + version 비교. 화면이 읽은 updated_at 과 다르면 다른 사용자가 먼저 저장한 것이다. */
    private CamelHashMap lockBoard(Long boardId, LocalDateTime version) {
        CamelHashMap board = boardAdminMapper.selectBoardForUpdate(boardId).orElseThrow(() -> new BusinessException(BoardErrorCode.BOARD_NOT_FOUND));
        if (!Objects.equals(version, board.getLocalDateTime("version"))) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        return board;
    }

    private static void requireKnownType(BoardSave request) {
        if (!BoardTypes.ALL.contains(request.boardTypeCode())) {
            throw new BusinessException(BoardErrorCode.TYPE_UNSUPPORTED);
        }
    }

    /**
     * 의존 항목을 맞춘다: 첨부 해제면 정책 NULL, 고정 해제면 상한 NULL(허용이면 기본 3).
     * [주의] HTML 정제기가 없어 양식 본문은 태그를 제거한 평문만 저장한다. TODO:[개선안] 정제기 도입(의존성 승인 필요)
     */
    private static BoardSave normalize(BoardSave r) {
        boolean attach = YesNo.Y.equals(r.attachYn());
        boolean pin = YesNo.Y.equals(r.pinAllowYn());
        return new BoardSave(r.boardCode(), r.boardNm().trim(), r.boardTypeCode(), r.scopeTypeCode(), r.ownerDeptId(),
                StringUtils.stripTags(StringUtils.nvl(r.description(), "")).trim(), r.useYn(), r.commentYn(), r.approvalYn(), r.attachYn(),
                attach ? r.fileBizType() : null, r.anonYn(), r.secretAllowYn(), r.pinAllowYn(),
                pin ? (r.pinMax() == null ? DEFAULT_PIN_MAX : r.pinMax()) : null, r.newDays(), blankToNull(r.categoryGrpCode()), r.categoryReqYn(),
                r.tplTitle() == null ? null : StringUtils.stripTags(r.tplTitle()), r.tplBody() == null ? null : StringUtils.stripTags(r.tplBody()),
                r.authors(), r.forceEmptyYn(), r.version());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    /**
     * 권한 규칙 검증(관리 ⊃ 쓰기·댓글 ⊃ 읽기), 중복·사용 불가 그룹 거부, 빈 목록은 확인 필요.
     * 값은 모두 Y/N 으로 확정해 돌려준다.
     */
    private List<Author> validateAuthors(List<Author> authors, String forceEmptyYn) {
        List<Author> list = authors == null ? List.of() : authors;
        if (list.isEmpty() && !YesNo.Y.equals(forceEmptyYn)) {
            throw new BusinessException(BoardErrorCode.EMPTY_AUTHORS);
        }
        List<Author> result = new ArrayList<>();
        Set<Long> ids = new HashSet<>();
        for (Author a : list) {
            if (!ids.add(a.authorGrpId())) {
                throw new BusinessException(CommonErrorCode.INVALID_INPUT);
            }
            boolean read = YesNo.Y.equals(a.readYn());
            boolean write = YesNo.Y.equals(a.writeYn());
            boolean comment = YesNo.Y.equals(a.commentYn());
            boolean manage = YesNo.Y.equals(a.manageYn());
            if ((write || comment || manage) && !read || manage && !(write && comment)) {
                throw new BusinessException(BoardErrorCode.AUTHOR_RULE);
            }
            result.add(new Author(a.authorGrpId(), yn(read), yn(write), yn(comment), yn(manage)));
        }
        if (!ids.isEmpty() && boardAdminMapper.countUsableRoles(new ArrayList<>(ids)) != ids.size()) {
            throw new BusinessException(BoardErrorCode.ROLE_INVALID);
        }
        return result;
    }

    private void replaceAuthors(Long boardId, List<Author> authors, String actor) {
        boardAdminMapper.deleteBoardAuthors(boardId);
        authors.forEach(a -> boardAdminMapper.insertBoardAuthor(boardId, a, actor));
    }

    private static String yn(boolean value) {
        return value ? YesNo.Y : YesNo.N;
    }

    private static String describe(CamelHashMap board) {
        return "nm=" + board.getString("boardNm") + ", type=" + board.getString("boardTypeCode") + ", scope=" + board.getString("scopeTypeCode")
                + ", use=" + board.getString("useYn") + ", comment=" + board.getString("commentYn") + ", approval=" + board.getString("approvalYn")
                + ", attach=" + board.getString("attachYn") + ", anon=" + board.getString("anonYn") + ", secret=" + board.getString("secretAllowYn")
                + ", pin=" + board.getString("pinAllowYn") + "/" + board.getInteger("pinMax") + ", new=" + board.getInteger("newDays")
                + ", cat=" + board.getString("categoryGrpCode") + ", tplBody=" + length(board.getString("tplBody"));
    }

    private static String describe(BoardSave r) {
        return "nm=" + r.boardNm() + ", type=" + r.boardTypeCode() + ", scope=" + r.scopeTypeCode() + ", use=" + r.useYn() + ", comment=" + r.commentYn()
                + ", approval=" + r.approvalYn() + ", attach=" + r.attachYn() + ", anon=" + r.anonYn() + ", secret=" + r.secretAllowYn()
                + ", pin=" + r.pinAllowYn() + "/" + r.pinMax() + ", new=" + r.newDays() + ", cat=" + r.categoryGrpCode() + ", tplBody=" + length(r.tplBody());
    }

    /** 양식 본문은 이력에 길이만 남긴다(본문 전체 저장 금지). */
    private static int length(String value) {
        return value == null ? 0 : value.length();
    }

    private static String authorSummary(List<CamelHashMap> rows) {
        return rows.stream().map(r -> r.getString("authorGrpCode") + ":" + (YesNo.Y.equals(r.getString("readYn")) ? "R" : "")
                + (YesNo.Y.equals(r.getString("writeYn")) ? "W" : "") + (YesNo.Y.equals(r.getString("commentYn")) ? "C" : "")
                + (YesNo.Y.equals(r.getString("manageYn")) ? "M" : "")).collect(Collectors.joining(";"));
    }

    private static BoardAdminResponses.BoardRow toRow(CamelHashMap r) {
        return new BoardAdminResponses.BoardRow(r.getLong("boardId"), r.getString("boardCode"), r.getString("boardNm"), r.getString("boardTypeCode"),
                r.getString("scopeTypeCode"), r.getString("useYn"), r.getInt("sortOrdr", 0), r.getLong("postCnt", 0L), r.getLocalDateTime("version"));
    }

    private static BoardAdminResponses.BoardDetail toDetail(CamelHashMap r) {
        return new BoardAdminResponses.BoardDetail(r.getLong("boardId"), r.getString("boardCode"), r.getString("boardNm"), r.getString("boardTypeCode"),
                r.getString("scopeTypeCode"), r.getLong("ownerDeptId"), r.getString("ownerDeptNm"), r.getString("description"), r.getString("useYn"),
                r.getString("commentYn"), r.getString("approvalYn"), r.getString("attachYn"), r.getString("fileBizType"), r.getString("anonYn"),
                r.getString("secretAllowYn"), r.getString("pinAllowYn"), r.getInteger("pinMax"), r.getInt("newDays", 0), r.getString("categoryGrpCode"),
                r.getString("categoryReqYn"), r.getString("tplTitle"), r.getString("tplBody"), r.getLong("postCnt", 0L), r.getLong("pinCnt", 0L),
                BoardTypes.ownerScreen(r.getString("boardTypeCode")), r.getString("updatedBy"), r.getLocalDateTime("version"));
    }

    private static BoardAdminResponses.AuthorRow toAuthorRow(CamelHashMap r) {
        return new BoardAdminResponses.AuthorRow(r.getLong("authorGrpId"), r.getString("authorGrpCode"), r.getString("authorGrpNm"), r.getString("useYn"),
                r.getString("readYn"), r.getString("writeYn"), r.getString("commentYn"), r.getString("manageYn"));
    }

    private static BoardAdminResponses.HistoryItem toHistory(CamelHashMap r) {
        return new BoardAdminResponses.HistoryItem(r.getLong("changeHisId"), r.getLocalDateTime("createdAt"), r.getString("createdBy"),
                r.getString("actionCode"), r.getString("beforeVal"), r.getString("afterVal"), r.getString("changeReason"));
    }
}

/* ============================================================================
 * [코드 리뷰] 게시판 설정 서비스.
 * - 데이터 흐름: Controller → 관리자 확인 → 행 잠금·version → 규칙 검증 → 반영 → tb_master_change_his(BOARD).
 * - 보안 관련: 관리자 전용, 코드 불변, 양식 본문 태그 제거(HTML 정제기 도입 전 임시), 이력에는 본문 길이만 기록 →
 *   Sonar·ZAP 점검 대상.
 * - TODO:[개선안] OWASP HTML Sanitizer 도입(의존성 승인 필요) 후 양식 HTML 허용 목록 정제, 포털 권한 판정을 tb_board_author 로 전환.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 낙관적 잠금: 화면이 읽은 updated_at 을 되돌려 보내고, UPDATE WHERE updated_at = 그 값 이 0건이면 다른 사람이 먼저 저장한 것이다(409).
 * 2) 권한 일괄 교체: 부분 수정 대신 "지우고 다시 넣기"를 한 트랜잭션에서 하면 중간 상태가 남지 않는다.
 * ============================================================================
 */
