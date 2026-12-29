/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.service.PortalPostReader
 * 프로그램 목적: "이 사용자가 이 글을 볼 수 있는가"를 한 곳에서 판정한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 볼 수 있는 글 조회 2) 비공개 차단 3) 첨부 판정
 * 코딩 순서 : requireReadable → canRead
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board.service;

import org.springframework.stereotype.Component;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.board.BoardErrorCode;
import com.ruda.wcp.module.content.board.mapper.PortalPostMapper;
import com.ruda.wcp.global.security.UserScope;

import lombok.RequiredArgsConstructor;

@Component // 상세·댓글·추천·첨부가 같은 판정을 쓰도록 분리
@RequiredArgsConstructor
public class PortalPostReader {

    private final PortalPostMapper postMapper;

    /**
     * 메소드명 : requireReadable
     * 하는 일  : 볼 수 있는 글을 돌려준다. 삭제·권한 없음·남의 비공개 글은 모두 404.
     * @param postId 게시글 ID
     * @param scope  로그인 사용자
     * @return 게시글 행
     * @throws BusinessException 볼 수 없는 글
     */
    public CamelHashMap requireReadable(Long postId, UserScope scope) {
        CamelHashMap row = postMapper.selectPost(postId, scope)
                .orElseThrow(() -> new BusinessException(BoardErrorCode.POST_NOT_FOUND));
        if ("Y".equals(row.getString("maskedYn"))) {
            throw new BusinessException(BoardErrorCode.POST_NOT_FOUND);
        }
        return row;
    }

    /** 첨부 다운로드 판정용. */
    public boolean canRead(Long postId, UserScope scope) {
        return postMapper.selectPost(postId, scope).filter(row -> !"Y".equals(row.getString("maskedYn"))).isPresent();
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 노출 판정. 데이터 흐름: postId + UserScope → SQL 조건.
 *
 * [초보자 핵심 개념]
 * 1) 단일 판정 지점 : 규칙이 한 곳이면 우회 경로가 생기지 않는다.
 * 2) Optional.filter : 조건에 안 맞으면 빈 값이 된다.
 * ============================================================================
 */
