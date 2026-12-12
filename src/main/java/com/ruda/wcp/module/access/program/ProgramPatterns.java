package com.ruda.wcp.module.access.program;

/**
 * 프로그램 API 요청 검증용 정규식 상수. DTO·Controller 마다 같은 정규식을 복사하지 않고 이 상수를 사용한다.
 * 허용값을 바꿀 때 이 파일 한 곳만 수정하면 모든 요청 검증에 반영된다.
 */
public final class ProgramPatterns {

    /** HTTP 메서드 허용값 */
    public static final String HTTP_METHOD = "^(GET|POST|PUT|PATCH|DELETE)$";

    /** 프로그램 유형: SCR 화면 / API / BAT 배치 */
    public static final String PROG_TYPE = "^(SCR|API|BAT)$";
    /** 업무 구분 코드 */
    public static final String BIZ_CODE = "^(FIN|SALE|PUR|LOGI|CS|HR|SYS)$";
    /** 화면 지원 버튼·요구 행위 권한 코드 */
    public static final String ACTION = "^(READ|CREATE|UPDATE|DELETE|EXCEL)$";
    /** 화면 URL: / 로 시작, 영문·숫자·/ _ - 와 선택적 .html (.. 와 // 는 Service 에서 추가로 막는다) */
    public static final String SCR_URL = "^/[A-Za-z0-9/_-]+(\\.html)?$";
    /** API URL: / 로 시작, 영문·숫자·/ _ { } - */
    public static final String API_URL = "^/[A-Za-z0-9/_{}-]*$";
    /** 배치 Job 경로(ID): 영문으로 시작, 영문·숫자·_ . - */
    public static final String BAT_URL = "^[A-Za-z][A-Za-z0-9_.-]{0,99}$";
    /** 보안 매핑 API 경로(Ant Pattern: * 허용) */
    public static final String MAP_PATH = "^/[A-Za-z0-9/_{}*-]*$";
    /** 배치 Cron 표현식(빈 값 허용) */
    public static final String CRON = "^[0-9A-Za-z*/,?# -]{0,50}$";

    private ProgramPatterns() {
    }
}
