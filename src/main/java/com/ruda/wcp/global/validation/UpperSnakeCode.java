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
 * 파일명: com.ruda.wcp.global.validation.UpperSnakeCode
 * 프로그램 목적: 업무 코드값(코드그룹 코드, 권한그룹 코드 등) 형식을 "영문 대문자·숫자·밑줄"로 통일 검증한다.
 *  - 업무 설명: 예) USE_YN, SYSTEM_ADMIN. 길이는 컬럼마다 달라서 @Size(max = 컬럼 길이)를 함께 붙인다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 대문자·숫자·밑줄 외 문자 거부(공백·소문자·특수문자·한글)  2) 공통 오류 메시지
 * 코딩 순서 : ① @Pattern 합성 → ② @Constraint 선언 → ③ 기본 속성
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성 (commoncode·role 모듈의 정규식 중복 선언을 공통화)
 * ============================================================================
 * 사용 예) @NotBlank @UpperSnakeCode @Size(max = 30) private String codeGrpCode;
 * [주의] null 은 통과한다 → 필수값이면 @NotBlank 와 함께 사용한다.
 */
@Documented // Javadoc 에 표시
@Pattern(regexp = UpperSnakeCode.REGEXP) // 실제 검사는 @Pattern 이 수행
@ReportAsSingleViolation // 실패 시 아래 message 하나만 보고
@Constraint(validatedBy = {}) // Bean Validation 제약으로 등록 (합성 전용)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE}) // 필드·파라미터·List<@UpperSnakeCode String> 에 사용
@Retention(RetentionPolicy.RUNTIME) // 실행 중 검증기가 읽을 수 있게 유지
public @interface UpperSnakeCode {

    String REGEXP = "^[A-Z0-9_]+$";

    String message() default "영문 대문자, 숫자, 밑줄(_)만 입력할 수 있습니다.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

/* ============================================================================
 * [코드 리뷰] 업무 코드 형식 공통 검증. 데이터 흐름: DTO 필드 → @Valid → 실패 시 400 fieldErrors.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 검증 규칙 공통화 : 같은 정규식을 모듈마다 쓰면 한쪽만 고쳐지는 일이 생긴다. 이름 있는 어노테이션 하나로 모은다.
 * 2) 형식(@UpperSnakeCode)과 길이(@Size) 분리 : 형식은 공통, 길이는 테이블 컬럼마다 다르므로 따로 지정한다.
 * ============================================================================
 */
