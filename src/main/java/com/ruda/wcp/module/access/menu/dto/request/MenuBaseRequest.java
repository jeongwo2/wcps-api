package com.ruda.wcp.module.access.menu.dto.request;

import org.apache.commons.lang3.StringUtils;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.access.menu.model.Menu;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.menu.dto.request.MenuBaseRequest
 * 프로그램 목적: 메뉴 등록 요청(그대로 사용)이자 수정 요청(MenuUpdateRequest)의 공통 항목·검증.
 *  - 업무 설명: 메뉴 유형별 URL 규칙 - group(분류): URL 없음, main/popup(화면): / 로 시작, link(외부): http(s)://
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 필드·검증(@UpperSnakeCode·@YesNo 재사용)  2) 유형별 URL 검증  3) DB 모델 변환(toModel)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.12  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class MenuBaseRequest {

    public static final String TYPE_GROUP = "group";
    public static final String TYPE_MAIN = "main";
    public static final String TYPE_POPUP = "popup";
    public static final String TYPE_LINK = "link";
    /** 화면 경로: / 로 시작, 영문·숫자·경로 기호만 (스크립트·공백·따옴표 차단) */
    private static final String PAGE_URL_REGEXP = "^/[A-Za-z0-9._~/-]*$";
    /** 외부 링크: http(s):// + 공백·꺾쇠·따옴표 없는 문자 (javascript: 등 스킴 차단) */
    private static final String LINK_URL_REGEXP = "^https?://[^\\s<>\"']+$";

    /** 상위 메뉴 PK (최상위는 null) */
    @Positive
    private Long parentMenuId;

    @NotBlank
    @Size(max = 20)
    @UpperSnakeCode
    private String menuCode;

    @NotBlank
    @Size(max = 100)
    private String menuNm;

    @NotBlank
    @Pattern(regexp = "^(group|main|popup|link)$")
    private String menuTypeCode;

    @Size(max = 255)
    private String menuUrl;

    /** 아이콘 코드 (영소문자·숫자·하이픈) */
    @Size(max = 50)
    @Pattern(regexp = "^[a-z0-9-]+$")
    private String iconCode;

    @NotNull
    @Min(0)
    @Max(99_999)
    private Integer sortOrdr;

    @NotBlank
    @YesNo
    private String displayYn;

    @NotBlank
    @YesNo
    private String useYn;

    /** 메뉴 유형별 URL 규칙. 유형 값 자체의 오류는 @Pattern 이 따로 알려 준다. */
    @JsonIgnore // JSON 입출력 대상이 아님 (검증 전용)
    @AssertTrue(message = "메뉴 유형에 맞는 URL 을 입력해 주세요. (분류: 없음, 기본·팝업 화면: /경로, 외부링크: http(s)://)")
    public boolean isMenuUrlValidForType() {
        if (TYPE_GROUP.equals(menuTypeCode)) {
            return StringUtils.isBlank(menuUrl);
        }
        if (TYPE_MAIN.equals(menuTypeCode) || TYPE_POPUP.equals(menuTypeCode)) {
            return menuUrl != null && menuUrl.trim().matches(PAGE_URL_REGEXP);
        }
        if (TYPE_LINK.equals(menuTypeCode)) {
            return menuUrl != null && menuUrl.trim().matches(LINK_URL_REGEXP);
        }
        return true;
    }

    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 → DB 모델. 문자열은 앞뒤 공백 제거, 빈 값은 null 로 통일
     * @param sysId  시스템 PK (URL 경로)
     * @param menuId 메뉴 PK (등록은 null, 수정은 URL 경로)
     * @return Menu 모델 (감사 컬럼은 Service 에서 설정)
     */
    public Menu toModel(Long sysId, Long menuId) {
        Menu menu = new Menu();
        menu.setMenuId(menuId);
        menu.setSysId(sysId);
        menu.setParentMenuId(parentMenuId);
        menu.setMenuCode(StringUtils.trim(menuCode));
        menu.setMenuNm(StringUtils.trim(menuNm));
        menu.setMenuTypeCode(menuTypeCode);
        menu.setMenuUrl(StringUtils.trimToNull(menuUrl));
        menu.setIconCode(StringUtils.trimToNull(iconCode));
        menu.setSortOrdr(sortOrdr);
        menu.setDisplayYn(displayYn);
        menu.setUseYn(useYn);
        return menu;
    }
}

/* ============================================================================
 * [코드 리뷰] 메뉴 등록·수정 공통 요청. 데이터 흐름: JSON → @Valid(필드·URL 규칙) → toModel → MenuMapper.
 * - 보안: URL 은 정규식 화이트리스트로 javascript:·data: 같은 스킴과 HTML 특수문자를 막는다 (화면 링크 XSS 방지).
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) @AssertTrue : 여러 필드를 함께 봐야 하는 검증을 boolean 메서드로 만든다. false 면 400 과 메시지가 내려간다.
 * 2) 상속으로 중복 제거 : 등록·수정 공통 필드를 부모에 두고, 수정에만 있는 version 은 자식(MenuUpdateRequest)에 둔다.
 * ============================================================================
 */
