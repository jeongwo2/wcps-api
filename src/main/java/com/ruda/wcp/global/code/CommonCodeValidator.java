package com.ruda.wcp.global.code;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.code.CommonCodeValidator
 * 프로그램 목적: @CommonCode 가 붙은 값이 해당 코드그룹의 사용 중인 코드인지 CodeProvider 로 검사한다.
 *  - 책임      : 공통코드 값 검증 (null 은 통과, 빈 문자열은 거부)
 *  - 허용 의존 : global.code.CodeProvider
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.25  WCPS    최초작성
 * ============================================================================
 */
public class CommonCodeValidator implements ConstraintValidator<CommonCode, String> {

    private final CodeProvider codeProvider; // Spring 이 검증기 Bean 을 만들 때 생성자로 주입 (SpringConstraintValidatorFactory)
    private String groupCode;

    public CommonCodeValidator(CodeProvider codeProvider) {
        this.codeProvider = codeProvider;
    }

    @Override
    public void initialize(CommonCode annotation) {
        this.groupCode = annotation.group();
    }

    /**
     * 메소드명 : isValid
     * 하는 일  : 값이 코드그룹에 등록된 사용 중인 코드인지 검사한다.
     * @param value   검사할 값
     * @param context 검증 컨텍스트
     * @return null 이거나 유효한 코드면 true
     */
    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || codeProvider.isValid(groupCode, value);
    }
}

/* ============================================================================
 * [코드 리뷰] 데이터 흐름: 요청 값 → CodeProvider.isValid(캐시) → 통과/400.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) null 통과 : 필수 여부는 @NotBlank 가 맡고, 이 검증기는 값이 있을 때 코드표 등록 여부만 본다.
 * 2) 검증기에도 DI : Spring 이 검증기를 Bean 처럼 만들어 주므로 생성자로 다른 Bean(CodeProvider)을 받을 수 있다.
 * ============================================================================
 */
