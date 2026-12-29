/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.model.PortalBoardComment
 * 프로그램 목적: 댓글 저장 파라미터.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 내용 2) 답글 대상 3) 익명 여부
 * 코딩 순서 : BaseAuditModel 상속
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board.model;

import com.ruda.wcp.global.audit.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PortalBoardComment extends BaseAuditModel {
    private Long commentId;
    private Long postId;
    private Long authorId;
    private Long parentCommentId;
    private String anonYn;
    private String body;
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 댓글 저장. 데이터 흐름: Request → Model → SQL.
 *
 * [초보자 핵심 개념]
 * 1) useGeneratedKeys : INSERT 후 생성된 PK 가 commentId 에 채워진다.
 * 2) Lombok : getter/setter 를 자동 생성한다.
 * ============================================================================
 */
