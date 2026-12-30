package com.ruda.wcp.global.openapi;

/** 외부에서 받은 글·링크 정리. 화면은 textContent 로만 출력한다. */
public final class ExtText {

    private ExtText() {
    }

    /** 태그를 지우고 자주 쓰는 HTML 기호를 글자로 바꾼다. */
    public static String plain(String text) {
        return text.replaceAll("<[^<>]*>", "").replace("&quot;", "\"").replace("&#39;", "'").replace("&lt;", "<")
                .replace("&gt;", ">").replace("&amp;", "&").trim();
    }

    /** javascript: 같은 주소가 화면 링크가 되지 않게 http(s) 만 통과시킨다. */
    public static boolean isWebLink(String link) {
        return link.startsWith("https://") || link.startsWith("http://");
    }
}
