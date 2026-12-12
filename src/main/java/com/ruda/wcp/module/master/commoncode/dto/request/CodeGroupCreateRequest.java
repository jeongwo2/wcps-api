package com.ruda.wcp.module.master.commoncode.dto.request;

import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.module.master.commoncode.model.CodeGroup;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.commoncode.dto.request.CodeGroupCreateRequest
 * 프로그램 목적: 코드그룹 등록 요청 데이터를 받는다. 공통 항목은 CodeGroupBaseRequest, 여기에는 등록 시에만 받는 코드그룹 코드를 둔다.
 *  - 업무 설명: PK(code_grp_id)는 DB 가 발급하므로 받지 않는다 (과다 할당 방지).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 코드그룹 코드 형식 검증  2) 등록용 DB 모델 변환
 * 코딩 순서 : ① 부모 상속 → ② 등록 전용 필드·검증 → ③ toModel()
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * 2026.11.11  WCPS    코드 형식 검증을 공통 @UpperSnakeCode 로 변경
 * ============================================================================
 */
@Getter // getter 자동 생성
@Setter // setter 자동 생성 (JSON → DTO 변환용)
public class CodeGroupCreateRequest extends CodeGroupBaseRequest {

    /** 코드그룹 코드: 영문 대문자·숫자·밑줄(공통 @UpperSnakeCode), 1~30자(code_grp_code 컬럼 길이) */
    @NotBlank // 필수 입력
    @UpperSnakeCode // 공통 검증: 특수문자·소문자·공백 거부 (정규식 직접 선언 금지)
    @Size(max = 30) // 컬럼 길이
    private String codeGrpCode;

    /**
     * 메소드명 : toModel
     * 하는 일  : 등록용 DB 모델 생성 (PK 는 null → INSERT 후 DB 가 발급)
     * @return 코드그룹 코드까지 채워진 CodeGroup
     */
    public CodeGroup toModel() {
        CodeGroup codeGroup = toModel(null);
        codeGroup.setCodeGrpCode(codeGrpCode);
        return codeGroup;
    }
}

/* ============================================================================
 * [코드 리뷰] 등록 전용 DTO. 데이터 흐름: POST JSON → DTO → @Valid → toModel() → insertCodeGroup.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 공통 검증 재사용 : 형식은 @UpperSnakeCode(전 모듈 공통), 길이는 @Size(컬럼마다 다름)로 나눠 선언한다.
 * 2) 요청 전용 DTO : DB 모델을 요청으로 직접 받으면 PK·감사 컬럼까지 조작될 수 있다. 받을 항목만 DTO 에 둔다.
 * ============================================================================
 */
