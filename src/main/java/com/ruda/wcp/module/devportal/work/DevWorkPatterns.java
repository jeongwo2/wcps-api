package com.ruda.wcp.module.devportal.work;

/**
 * 개발 작업 요청 검증용 정규식 상수. DTO·Controller 마다 같은 정규식을 복사하지 않고 이 상수를 사용한다.
 * 허용값을 바꿀 때 이 파일 한 곳만 수정하면 모든 요청 검증에 반영된다.
 */
public final class DevWorkPatterns {

    /** 작업 상태 허용값 */
    public static final String TASK_STATUS = "TODO|IN_PROGRESS|DONE";

    private DevWorkPatterns() {
    }
}
