/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.service.PortalPostQueryService
 * 프로그램 목적: 게시글 목록·상세·임시저장 조회.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 목록(비공개 가림) 2) 상세(조회수 하루 1회·이전/다음) 3) 임시저장
 * 코딩 순서 : posts → post → drafts
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.module.content.attachment.service.AttachmentService;
import com.ruda.wcp.module.content.board.PortalBoardCodes;
import com.ruda.wcp.module.content.board.dto.request.PortalBoardSearchRequest;
import com.ruda.wcp.module.content.board.dto.response.PortalPostResponse;
import com.ruda.wcp.module.content.board.mapper.PortalPostMapper;
import com.ruda.wcp.global.security.UserScope;
import com.ruda.wcp.global.security.UserScopeResolver;

import lombok.RequiredArgsConstructor;

@Service // 게시글 조회
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PortalPostQueryService {

    private static final String HIDDEN_TITLE = "비공개 글입니다.";
    private static final String ANONYMOUS = "익명";

    private final PortalPostMapper postMapper;
    private final PortalPostReader reader;
    private final PortalCommentService commentService;
    private final AttachmentService attachmentService;
    private final UserScopeResolver userScopeResolver;

    /**
     * 메소드명 : posts
     * 하는 일  : 게시글 목록(고정글 먼저).
     * @param condition 검색 조건
     * @return 페이지 결과
     */
    public PageResponse<PortalPostResponse> posts(PortalBoardSearchRequest condition) {
        UserScope scope = userScopeResolver.current();
        long total = postMapper.countPosts(condition, scope);
        List<PortalPostResponse> rows = total == 0 ? List.of()
                : postMapper.selectPosts(condition, scope).stream().map(row -> toListItem(row, scope)).toList();
        return PageResponse.of(rows, total, condition);
    }

    /**
     * 메소드명 : post
     * 하는 일  : 상세 조회. 남의 게시 글은 하루에 한 번만 조회수를 올린다.
     * @param postId 게시글 ID
     * @return 본문·댓글·첨부·이전/다음 글
     */
    @Transactional // 조회수·열람 기록을 남기므로 쓰기 트랜잭션
    public PortalPostResponse post(Long postId) {
        UserScope scope = userScopeResolver.current();
        CamelHashMap row = reader.requireReadable(postId, scope);
        int views = row.getInt("viewCnt", 0) + countView(row, scope);
        Long boardId = row.getLong("boardId");
        return base(row, scope)
                .body(row.getString("body"))
                .views(views)
                .comments(commentService.commentsOf(row, scope, null, PortalBoardCodes.DETAIL_COMMENT_MAX))
                .files(attachmentService.list(row.getLong("fileGrpId")))
                .modReason(isMine(row, scope) ? row.getString("modReason") : null)
                .prevPost(neighbor(postId, boardId, true, scope))
                .nextPost(neighbor(postId, boardId, false, scope))
                .liked(postMapper.countMyLike(postId, scope.userId()) > 0)
                .build();
    }

    /**
     * 메소드명 : drafts
     * 하는 일  : 내 임시저장 글 목록.
     * @param boardId 게시판(선택)
     * @return 최신 수정순
     */
    public List<PortalPostResponse> drafts(Long boardId) {
        UserScope scope = userScopeResolver.current();
        return postMapper.selectDrafts(boardId, scope.userId()).stream()
                .map(row -> PortalPostResponse.builder().id(row.getLong("postId")).boardId(row.getLong("boardId"))
                        .title(row.getString("title")).updatedAt(row.getLocalDateTime("updatedAt"))
                        .fileCount(row.getInt("fileCnt", 0)).status(PortalBoardCodes.STATUS_DRAFT).mine(true).build())
                .toList();
    }

    /** 게시 중인 남의 글을 오늘 처음 열면 1, 아니면 0. */
    private int countView(CamelHashMap row, UserScope scope) {
        if (isMine(row, scope) || !PortalBoardCodes.STATUS_NORMAL.equals(row.getString("postStatusCode"))) {
            return 0;
        }
        Long postId = row.getLong("postId");
        boolean firstToday = postMapper.countReadToday(postId, scope.userId()) == 0;
        postMapper.upsertRead(postId, scope.userId());
        if (!firstToday) {
            return 0;
        }
        postMapper.increaseViews(postId);
        return 1;
    }

    private PortalPostResponse.Neighbor neighbor(Long postId, Long boardId, boolean older, UserScope scope) {
        return postMapper.selectNeighbor(postId, boardId, older, scope)
                .map(row -> new PortalPostResponse.Neighbor(row.getLong("postId"), row.getString("title")))
                .orElse(null);
    }

    private PortalPostResponse toListItem(CamelHashMap row, UserScope scope) {
        if ("Y".equals(row.getString("maskedYn"))) { // [주의] 남의 비공개 글은 제목·작성자·숫자를 보내지 않는다
            return PortalPostResponse.builder().id(row.getLong("postId")).boardId(row.getLong("boardId"))
                    .title(HIDDEN_TITLE).secret(true).createdAt(row.getLocalDateTime("createdAt")).build();
        }
        return base(row, scope).build();
    }

    /** 목록·상세에 공통인 항목. 익명 글은 이름·부서를 담지 않는다. */
    private PortalPostResponse.PortalPostResponseBuilder base(CamelHashMap row, UserScope scope) {
        boolean anonymous = "Y".equals(row.getString("anonYn"));
        return PortalPostResponse.builder()
                .id(row.getLong("postId"))
                .boardId(row.getLong("boardId"))
                .title(row.getString("title"))
                .authorName(anonymous ? ANONYMOUS : MaskingUtils.maskName(row.getString("authorName")))
                .department(anonymous ? null : row.getString("deptNm"))
                .mine(isMine(row, scope))
                .createdAt(row.getLocalDateTime("createdAt"))
                .updatedAt(row.getLocalDateTime("updatedAt"))
                .views(row.getInt("viewCnt", 0))
                .commentCount(row.getInt("commentCnt", 0))
                .categoryName(row.getString("catNm"))
                .fixed("Y".equals(row.getString("topYn")))
                .secret("Y".equals(row.getString("secretYn")))
                .anonymous(anonymous)
                .status(row.getString("postStatusCode"))
                .likeCount(row.getInt("likeCnt", 0))
                .fileCount(row.getInt("fileCnt", 0))
                .commentAllowed("Y".equals(row.getString("commentYn")));
    }

    private static boolean isMine(CamelHashMap row, UserScope scope) {
        return scope.userId().equals(row.getLong("authorId"));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 조회·가림 처리. 데이터 흐름: 조건 → Mapper → 응답 조립. TODO:[개선안] 상세의 댓글은 500건까지, 그 이상은 댓글 API 사용.
 *
 * [초보자 핵심 개념]
 * 1) 빌더 : 공통 항목을 먼저 채우고 화면별 항목을 덧붙인다.
 * 2) 가림 처리 : 값을 화면에서 숨기지 말고 서버에서 아예 보내지 않는다.
 * ============================================================================
 */
