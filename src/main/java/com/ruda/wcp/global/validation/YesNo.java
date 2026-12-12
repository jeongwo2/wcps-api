package com.ruda.wcp.global.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.validation.YesNo
 * 프로그램 목적: Y/N 여부 값(use_yn, del_yn 등) 검증 규칙을 어노테이션 하나로 재사용해, 정규식을 업무마다 다시 쓰지 않게 한다.
 *  - 업무 설명: DB 의 _yn 컬럼은 CHECK (Y/N) 제약이 있으므로, 서버에서도 같은 규칙으로 먼저 걸러 400 으로 안내한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) Y 또는 N 만 허용  2) 공통 오류 메시지
 * 코딩 순서 : ① @Pattern 합성 → ② @Constraint 선언 → ③ message·groups·payload 기본 속성
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 * [주의] null 은 통과한다 → 필수값이면 @NotBlank 와 함께 사용한다.
 */
@Documented // Javadoc 에 어노테이션 표시
@Pattern(regexp = YesNo.REGEXP) // 실제 검사는 @Pattern 이 수행 (합성 어노테이션)
@ReportAsSingleViolation // 실패 시 @Pattern 메시지 대신 아래 message 하나만 보고
@Constraint(validatedBy = {}) // Bean Validation 제약으로 등록 (별도 검증 클래스 없이 합성만 사용)
@Target({ElementType.FIELD, ElementType.PARAMETER}) // 필드·메서드 파라미터에 사용 가능
@Retention(RetentionPolicy.RUNTIME) // 실행 중에도 유지되어야 검증기가 읽을 수 있다
public @interface YesNo {

    String REGEXP = "^[YN]$";

    /** 예 / 사용 - 코드에서 "Y" 문자열을 직접 쓰지 않고 이 상수를 사용한다 (매직 값 방지) */
    String Y = "Y";

    /** 아니오 / 미사용 */
    String N = "N";

    String message() default "Y 또는 N 만 입력할 수 있습니다.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

/* ============================================================================
 * [코드 리뷰] 공통 Y/N 검증. 데이터 흐름: DTO 필드 @YesNo → @Valid → 실패 시 400 fieldErrors[{field, "Y 또는 N 만 ..."}].
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 합성 어노테이션 : 기존 어노테이션(@Pattern)을 묶어 이름 있는 규칙(@YesNo)을 만든다. 규칙을 바꿀 때 한 곳만 고치면 된다.
 * 2) @Retention(RUNTIME) : 어노테이션은 기본적으로 실행 중에 사라질 수 있다. 실행 중 검사해야 하는 규칙은 RUNTIME 으로 지정한다.
 * ============================================================================
 */
