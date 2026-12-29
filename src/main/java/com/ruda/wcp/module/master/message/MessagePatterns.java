package com.ruda.wcp.module.master.message;

/**
 * 메시지 요청 검증용 정규식 상수. DTO·Controller 마다 같은 정규식을 복사하지 않고 이 상수를 사용한다.
 * 허용값을 바꿀 때 이 파일 한 곳만 수정하면 모든 요청 검증에 반영된다.
 */
public final class MessagePatterns {

    /** 메시지 수준 허용값 */
    public static final String LEVEL = "^(INFO|CONFIRM|WARN|ERROR|VALID)$";

    public static final String CODE = "^[A-Z][A-Z0-9_-]{1,49}$";

    private MessagePatterns() {
    }
}
