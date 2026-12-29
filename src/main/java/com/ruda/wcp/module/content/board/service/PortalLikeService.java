/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.service.PortalLikeService
 * 프로그램 목적: 게시글 추천·추천 취소.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 노출 확인 2) 내 글 차단 3) 추천 수 반환
 * 코딩 순서 : like → unlike
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.board.BoardErrorCode;
import com.ruda.wcp.module.content.board.PortalBoardCodes;
import com.ruda.wcp.module.content.board.dto.response.PortalLikeResponse;
import com.ruda.wcp.module.content.board.mapper.PortalPostMapper;
import com.ruda.wcp.global.security.UserScope;
import com.ruda.wcp.global.security.UserScopeResolver;

import lombok.RequiredArgsConstructor;

@Service // 추천
@RequiredArgsConstructor
@Transactional
public class PortalLikeService {

    private final PortalPostMapper postMapper;
    private final PortalPostReader reader;
    private final UserScopeResolver userScopeResolver;

    /** 추천. 이미 추천했으면 그대로 둔다(여러 번 눌러도 1번). */
    public PortalLikeResponse like(Long postId) {
        UserScope scope = userScopeResolver.current();
        CamelHashMap post = reader.requireReadable(postId, scope);
        if (scope.userId().equals(post.getLong("authorId"))) {
            throw new BusinessException(BoardErrorCode.OWN_POST_LIKE);
        }
        if (!PortalBoardCodes.STATUS_NORMAL.equals(post.getString("postStatusCode"))) {
            throw new BusinessException(BoardErrorCode.STATE_INVALID);
        }
        postMapper.insertLike(postId, scope.userId());
        return new PortalLikeResponse(true, postMapper.countLikes(postId));
    }

    /** 추천 취소. */
    public PortalLikeResponse unlike(Long postId) {
        UserScope scope = userScopeResolver.current();
        reader.requireReadable(postId, scope);
        postMapper.deleteLike(postId, scope.userId());
        return new PortalLikeResponse(false, postMapper.countLikes(postId));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 추천. 데이터 흐름: postId → 추천 테이블 → 수.
 *
 * [초보자 핵심 개념]
 * 1) 멱등 : 같은 요청을 반복해도 결과가 같다.
 * 2) 복합 PK : (글, 사용자) 조합이 한 번만 저장된다.
 * ============================================================================
 */
