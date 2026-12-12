package com.ruda.wcp.module.master.commoncode.dto.request;

import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.master.commoncode.model.CodeGroup;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.commoncode.dto.request.CodeGroupBaseRequest
 * 프로그램 목적: 코드그룹 등록·수정 요청의 공통 항목과 검증 규칙을 한곳에 두어, 등록/수정 DTO 에 중복 선언하지 않게 한다.
 *  - 업무 설명: 길이 상한은 tb_cmmn_code_grp 컬럼 길이와 같다 (code_grp_nm 100, code_grp_desc 500).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 공통 필드 선언  2) 입력 검증 규칙  3) DB 모델 변환(toModel)
 * 코딩 순서 : ① 테이블 컬럼 확인 → ② 필드·검증 어노테이션 → ③ toModel 변환
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
@Getter // getter 자동 생성
@Setter // setter 자동 생성 (JSON → DTO 변환 시 Jackson 이 사용)
public abstract class CodeGroupBaseRequest { // abstract: 단독으로 쓰지 않고 등록/수정 DTO 가 상속해서 사용

    @NotBlank // 필수 입력 (null·빈 문자열·공백만 있는 값 거부)
    @Size(max = 100) // 최대 길이 = DB 컬럼 길이
    private String codeGrpNm;

    @Size(max = 500)
    private String codeGrpDesc;

    @NotBlank
    @YesNo // 공통 검증: Y 또는 N 만 허용
    private String useYn;

    @jakarta.validation.constraints.Size(max = 5)
    private java.util.List<@Size(max = 50) String> attrNames; // 확장속성 1~5 용도(선택)

    /**
     * 메소드명 : toModel
     * 하는 일  : 공통 항목을 DB 모델로 옮긴다. 감사 컬럼(등록자·수정자)은 Service 에서 로그인 정보로 설정한다.
     * @param codeGrpId 코드그룹 PK (등록은 null - DB 가 발급, 수정은 URL 경로 값)
     * @return 공통 항목이 채워진 CodeGroup
     */
    /** 확장속성 용도 i번째 값. 비어 있으면 NULL 로 저장한다 */
    private String attrName(int index) {
        return attrNames != null && attrNames.size() > index ? org.apache.commons.lang3.StringUtils.trimToNull(attrNames.get(index)) : null;
    }

    protected CodeGroup toModel(Long codeGrpId) {
        CodeGroup codeGroup = new CodeGroup();
        codeGroup.setCodeGrpId(codeGrpId);
        codeGroup.setCodeGrpNm(codeGrpNm);
        codeGroup.setCodeGrpDesc(codeGrpDesc);
        codeGroup.setUseYn(useYn);
        codeGroup.setAttr1Nm(attrName(0));
        codeGroup.setAttr2Nm(attrName(1));
        codeGroup.setAttr3Nm(attrName(2));
        codeGroup.setAttr4Nm(attrName(3));
        codeGroup.setAttr5Nm(attrName(4));
        return codeGroup;
    }
}

/* ============================================================================
 * [코드 리뷰] 등록·수정 공통 항목의 단일 원본. 데이터 흐름: JSON 본문 → (Jackson) DTO → @Valid 검증 → toModel → Mapper.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) Bean Validation(@NotBlank, @Size) : 규칙을 필드에 선언만 하면 @Valid 가 붙은 Controller 에서 자동 검사한다. 화면 검증과 별개로 서버 검증은 필수다.
 * 2) 상속(extends) : 공통 필드는 부모에 한 번만 두고, 자식(등록/수정 DTO)은 다른 부분만 추가해 중복을 없앤다.
 * ============================================================================
 */
