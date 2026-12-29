/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.dto.request.PortalPostRequest
 * 프로그램 목적: 게시글 등록·수정·임시저장 요청을 검증해 받는다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 길이·형식 검증 2) 임시저장 여부 판단 3) 저장 모델 변환
 * 코딩 순서 : 필드 → isDraft → toModel
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board.dto.request;

import java.time.LocalDateTime;
import java.util.List;

import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.content.board.PortalBoardCodes;
import com.ruda.wcp.module.content.board.model.PortalBoardPost;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** 작성자 ID·상태 같은 값은 요청으로 받지 않고 서버가 정한다(과다 할당 방지). */
public record PortalPostRequest(
        @Positive Long boardId,                       // /boards/{id}/posts 경로에서는 생략 가능
        @NotBlank @Size(max = 200) String title,      // DB VARCHAR(200)
        @Size(max = 16000) String body,               // TEXT 최대 바이트를 넘지 않게. 임시저장은 생략 가능
        @Pattern(regexp = "DRAFT|PUBLISH") String action,
        @Size(max = 50) String categoryName,
        @Positive Long deptId,                        // 부서 게시판의 게시부서
        @YesNo String secretYn,
        @YesNo String anonymousYn,
        @YesNo String commentYn,
        @Positive Long fileGrpId,
        @Size(max = PortalBoardCodes.ATTACH_MAX) List<@Positive Long> fileIds, // 수정 때 남길 파일
        LocalDateTime version) {                      // 동시 수정 확인용(조회한 updatedAt)

    /** 경로의 게시판 ID 를 채운 새 객체를 만든다(record 는 값을 바꿀 수 없다). */
    public PortalPostRequest withBoardId(Long pathBoardId) {
        return new PortalPostRequest(pathBoardId, title, body, action, categoryName, deptId, secretYn, anonymousYn,
                commentYn, fileGrpId, fileIds, version);
    }

    public boolean isDraft() {
        return PortalBoardCodes.ACTION_DRAFT.equals(action);
    }

    /** 화면 입력값만 담은 저장 모델. 게시판·작성자·상태는 Service 가 채운다. */
    public PortalBoardPost toModel() {
        PortalBoardPost post = new PortalBoardPost();
        post.setTitle(title.trim());
        post.setBody(body == null ? "" : body.trim());
        post.setCategoryName(categoryName == null || categoryName.isBlank() ? null : categoryName.trim());
        post.setSecretYn(yesNo(secretYn, "N"));
        post.setAnonYn(yesNo(anonymousYn, "N"));
        post.setCommentYn(yesNo(commentYn, "Y"));
        post.setFileGrpId(fileGrpId);
        return post;
    }

    private static String yesNo(String value, String defaultValue) {
        return value == null ? defaultValue : value;
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 요청 검증. 데이터 흐름: JSON → @Valid → toModel.
 *
 * [초보자 핵심 개념]
 * 1) Bean Validation : 어노테이션으로 입력 규칙을 선언한다.
 * 2) 과다 할당 : 화면이 보내면 안 되는 값까지 받아 저장하는 취약점.
 * ============================================================================
 */
