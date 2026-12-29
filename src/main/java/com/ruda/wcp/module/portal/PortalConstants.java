package com.ruda.wcp.module.portal;

/**
 * 일반사용자 포털 공통 상수. 알림 분류·서비스 상태·화면 이동 경로(menu-routes.js 와 같은 값)를 한 곳에 둔다.
 */
public final class PortalConstants {

    /** 알림함 분류(tb_ntcn_his.category_code, tb_user_ntcn_setting.category_code). */
    public static final String CAT_SERVICE = "SERVICE";

    /** 알림함에 쌓는 발송 채널(앱 내 알림). */
    public static final String CHANNEL_PUSH = "PUSH";

    /** 서비스 신청 상태. */
    public static final String SVC_REQUESTED = "REQUESTED";
    public static final String SVC_REJECTED = "REJECTED";

    /** 통합검색·알림에서 이동할 화면 경로. */
    public static final String PATH_NOTICE = "/user/cmn/noti-view";
    public static final String PATH_BOARD = "/user/cmn/brd-post";
    public static final String PATH_FAQ = "/user/cmn/faq";
    public static final String PATH_LIBRARY = "/user/doc/file-lib";
    public static final String PATH_DOCUMENT = "/user/doc/shr-mgt";
    public static final String PATH_SERVICE = "/user/myw/svc-req";
    public static final String PATH_APPROVAL_LINE = "/pages/apr/line-mgt.html";

    /** 즐겨찾기 최대 개수, 포털 홈 목록 건수. */
    public static final int FAVORITE_MAX = 10;
    public static final int HOME_LIST_SIZE = 5;

    /** 통합검색 결과 종류에 맞는 이동 경로. 알 수 없는 종류는 null. */
    public static String pathOf(String kind) {
        return switch (kind == null ? "" : kind) {
            case "NOTICE" -> PATH_NOTICE;
            case "BOARD" -> PATH_BOARD;
            case "FAQ" -> PATH_FAQ;
            case "LIBRARY" -> PATH_LIBRARY;
            case "DOCUMENT" -> PATH_DOCUMENT;
            default -> null;
        };
    }

    private PortalConstants() {
    }
}
