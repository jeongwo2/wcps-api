package com.ruda.wcp.shared.code;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/* ============================================================================
 * 파일명: com.ruda.wcp.shared.code.CodeKeyChecker
 * 프로그램 목적: 기동할 때 Java 코드 키(CodeKeys)가 코드표(DB)에 모두 등록돼 있는지 점검해, 코드와 DB 의 불일치를 로그로 알린다.
 *  - 업무 설명: 코드표 CHANGESQL 이 서버보다 늦게 반영된 경우(배포 순서 문제) 기동 로그에서 바로 원인을 찾을 수 있다.
 *  - 책임      : CodeKeys 의 모든 그룹·값이 CodeProvider 에 있는지 확인하고 없는 항목을 ERROR 로 한 줄씩 기록 (기동은 막지 않는다)
 *  - 허용 의존 : shared.code.CodeKeys, CodeProvider
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.25  WCPS    최초작성
 * ============================================================================
 */
@Component // 기동 후 한 번 실행되는 점검기 Bean (ApplicationRunner)
public class CodeKeyChecker implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CodeKeyChecker.class);
    private static final String GROUP_FIELD = "GROUP";

    private final CodeProvider codeProvider;

    public CodeKeyChecker(CodeProvider codeProvider) {
        this.codeProvider = codeProvider;
    }

    /**
     * 메소드명 : run
     * 하는 일  : CodeKeys 의 중첩 클래스를 훑어 그룹·값이 코드표에 있는지 확인한다.
     * @param args 기동 인자 (미사용)
     */
    @Override
    public void run(ApplicationArguments args) {
        int missing = 0;
        try {
            for (Class<?> group : CodeKeys.class.getDeclaredClasses()) {
                missing += check(group);
            }
        } catch (RuntimeException e) {
            // DB 미연결·테이블 없음 같은 문제는 별도 점검기(DatabaseConnectionChecker 등)가 알리므로 기동을 막지 않는다
            log.error("[공통코드] 코드 키 점검 실패: {}", e.getClass().getSimpleName());
            return;
        }
        if (missing > 0) {
            log.error("[공통코드] 코드표에 없는 코드 키 {}건. 코드표 CHANGESQL(공통코드 섹션)이 이 서버 버전보다 늦게 반영됐는지 확인하세요.", missing);
        } else {
            log.info("[공통코드] 코드 키 점검 완료: 모든 키가 코드표에 있습니다.");
        }
    }

    // 중첩 클래스 1개의 GROUP 상수와 나머지 문자열 상수를 코드표와 비교한다. 없는 항목 수를 돌려준다
    private int check(Class<?> group) {
        int missing = 0;
        try {
            String groupCode = (String) group.getDeclaredField(GROUP_FIELD).get(null);
            for (Field field : group.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) || GROUP_FIELD.equals(field.getName()) || field.getType() != String.class) {
                    continue;
                }
                String value = (String) field.get(null);
                if (!codeProvider.isValid(groupCode, value)) {
                    missing++;
                    log.error("[공통코드] 코드표에 없음: 그룹={}, 값={}", groupCode, value);
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("CodeKeys 구조 오류: " + group.getSimpleName(), e);
        }
        return missing;
    }
}

/* ============================================================================
 * [코드 리뷰] 코드 키 기동 점검기. 데이터 흐름: 기동 → CodeKeys 리플렉션 → CodeProvider.isValid → 불일치 ERROR 로그.
 * - 개선점: TODO:[개선안] 운영(prod)에서 불일치 시 기동 중단 여부를 설정으로 선택하게 할 수 있다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) ApplicationRunner : 스프링이 기동을 마친 뒤 자동 실행하는 코드. 설정 점검처럼 "한 번만" 필요한 일에 쓴다.
 * 2) 리플렉션 : 클래스의 필드를 코드로 읽는 기능. 상수 목록을 따로 관리하지 않고 CodeKeys 에 상수를 추가하면 점검 대상이 자동으로 늘어난다.
 * ============================================================================
 */
