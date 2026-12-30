package com.ruda.wcp.module.adminportal.contentadmin;

/**
 * 콘텐츠(배너) 요청 검증용 정규식 상수. DTO·Controller 마다 같은 정규식을 복사하지 않고 이 상수를 사용한다.
 * 허용값을 바꿀 때 이 파일 한 곳만 수정하면 모든 요청 검증에 반영된다.
 */
public final class ContentPatterns {

    /** FAQ 분류 허용값 (공통코드 FAQ_CATEGORY · tb_faq.ck_faq_category 와 동일: 인사·총무·IT·결재·표준·보안) */
    public static final String FAQ_CATEGORY = "HR|GA|IT|APR|STD|SEC";

    /** 배너 유형 허용값 */
    public static final String BANNER_TYPE = "BANNER|POPUP";

    /** 배너 노출 위치 허용값 */
    public static final String BANNER_POSITION = "HOME_TOP|HOME_MAIN|POPUP_CENTER";

    private ContentPatterns() {
    }
}
