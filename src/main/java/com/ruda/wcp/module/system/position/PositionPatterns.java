package com.ruda.wcp.module.system.position;

/**
 * 직급·직책 요청 검증용 정규식 상수. DTO·Controller 마다 같은 정규식을 복사하지 않고 이 상수를 사용한다.
 * 허용값을 바꿀 때 이 파일 한 곳만 수정하면 모든 요청 검증에 반영된다.
 */
public final class PositionPatterns {

    /** 기준 코드 형식 (구분 접두 + 숫자 5자리) */
    public static final String CODE = "(GR|PO|JB|JG)[0-9]{5}";

    private PositionPatterns() {
    }
}
