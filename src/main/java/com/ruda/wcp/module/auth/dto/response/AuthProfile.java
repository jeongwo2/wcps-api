package com.ruda.wcp.module.auth.dto.response;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.auth.dto.response.AuthProfile
 * 프로그램 목적: 인증 사용자 정보만 안전하게 응답한다.
 * 주요 기능 : 사용자 정보 및 허용된 메뉴 반환
 * 코딩 순서 : Service → 응답 DTO
 * 변경이력 : 2026.11.12 WCPS 최초작성
 * ============================================================================
 */
public record AuthProfile(
        @JsonProperty("user_id") Long userId,
        @JsonProperty("login_id") String loginId,
        @JsonProperty("user_name") String userName,
        List<String> roles,
        List<String> permissions,
        @JsonProperty("menu_items") List<AuthMenuItem> menuItems,
        @JsonProperty("redirect_path") String redirectPath) {
}

/* [코드 리뷰] 해시와 계정 내부 상태는 응답하지 않는다.
 * 핵심 개념: 응답 DTO는 노출 항목을 제한한다. 빈 목록은 권한 미부여를 뜻한다. */
