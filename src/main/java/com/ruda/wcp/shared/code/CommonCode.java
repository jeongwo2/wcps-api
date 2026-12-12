package com.ruda.wcp.shared.code;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/* ============================================================================
 * 파일명: com.ruda.wcp.shared.code.CommonCode
 * 프로그램 목적: 요청 값이 공통코드표(tb_cmmn_code)에 등록된 사용 중인 코드인지 검사하는 Bean Validation 어노테이션.
 *               @Pattern(regexp = "^(A|B|C)$") 처럼 코드값 목록을 정규식에 직접 쓰지 않게 한다.
 *  - 업무 설명: 코드표에 값을 추가하면 이 검증에도 바로 반영된다 (코드 수정·배포 불필요).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 그룹 코드 지정 검증  2) 공통 오류 메시지
 * 코딩 순서 : ① group 지정 → ② CommonCodeValidator 가 CodeProvider 로 검사
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.25  WCPS    최초작성
 * ============================================================================
 * 사용 예) @CommonCode(group = CodeKeys.AprvDocStatus.GROUP) private String statusCode;
 * [주의] null 은 통과한다 → 필수값이면 @NotBlank 와 함께 사용한다.
 */
@Documented // Javadoc 에 표시
@Constraint(validatedBy = CommonCodeValidator.class) // 실제 검사는 CommonCodeValidator
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE}) // 필드·파라미터·List<@CommonCode(...) String> 에 사용
@Retention(RetentionPolicy.RUNTIME) // 실행 중 검증기가 읽을 수 있게 유지
public @interface CommonCode {

    /** 코드그룹 코드 (CodeKeys.그룹.GROUP). */
    String group();

    String message() default "허용되지 않은 코드 값입니다.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

/* ============================================================================
 * [코드 리뷰] 공통코드 값 검증 어노테이션. 데이터 흐름: DTO 필드 → @Valid → CommonCodeValidator → CodeProvider(캐시) → 실패 시 400 fieldErrors.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 어노테이션 속성 : group 처럼 사용하는 쪽이 값을 지정한다. 컴파일 시점 상수만 쓸 수 있어 CodeKeys 의 GROUP 상수를 넘긴다.
 * 2) 검증기 분리 : 어노테이션은 "무엇을 검사"만 선언하고, 검사 방법은 ConstraintValidator 구현 클래스가 맡는다.
 * ============================================================================
 */
