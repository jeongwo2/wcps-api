/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.model.PortalBoardPost
 * 프로그램 목적: 게시글 저장 파라미터.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 입력값 2) 서버 결정값 3) 감사 컬럼
 * 코딩 순서 : BaseAuditModel 상속
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board.model;

import java.time.LocalDateTime;

import com.ruda.wcp.global.audit.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PortalBoardPost extends BaseAuditModel {
    private Long postId;
    private Long boardId;
    private Long authorId;        // 로그인 사용자에서 결정
    private String title;
    private String body;
    private String categoryName;
    private Long targetDeptId;    // 부서 게시판의 게시부서
    private String scopeCode;     // ALL | DEPT
    private String statusCode;
    private String secretYn;
    private String anonYn;
    private String commentYn;
    private Long fileGrpId;
    private LocalDateTime version; // null 이면 버전 확인 생략
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: INSERT/UPDATE 파라미터. 데이터 흐름: Request → Model → SQL.
 *
 * [초보자 핵심 개념]
 * 1) 감사 컬럼 : 누가 언제 만들고 고쳤는지 남기는 컬럼.
 * 2) 낙관적 잠금 : 저장 직전에 버전이 그대로인지 확인한다.
 * ============================================================================
 */
