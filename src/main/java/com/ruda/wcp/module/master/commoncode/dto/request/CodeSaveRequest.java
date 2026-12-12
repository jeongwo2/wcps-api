package com.ruda.wcp.module.master.commoncode.dto.request;

import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.master.commoncode.model.Code;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.commoncode.dto.request.CodeSaveRequest
 * 프로그램 목적: 상세 코드 등록·수정 요청 데이터를 받는다. 두 요청의 항목이 같아 DTO 하나로 공용한다.
 *  - 업무 설명: 소속 그룹 PK·상세 코드 PK 는 URL 경로로 받고 본문으로 받지 않는다(과다 할당 방지).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 입력 검증(@Valid)  2) DB 모델 변환
 * 코딩 순서 : ① 필드·검증 → ② toModel
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter // getter 자동 생성
@Setter // setter 자동 생성 (JSON → DTO 변환용)
public class CodeSaveRequest {

    @NotBlank // 필수 입력
    @UpperSnakeCode // 공통 검증: 영문 대문자·숫자·밑줄
    @Size(max = 30) // 컬럼 길이
    private String codeVal;

    @NotBlank
    @Size(max = 100)
    private String codeNm;

    @NotNull
    @Min(0)
    @Max(99999)
    private Integer sortOrdr;

    @NotBlank
    @YesNo // 공통 검증: Y 또는 N
    private String useYn;

    private java.time.LocalDate validFrom; // 유효기간 시작(선택)

    private java.time.LocalDate validTo; // 유효기간 종료(선택, 시작 이후는 Service 가 검증)

    @jakarta.validation.constraints.Size(max = 5)
    private java.util.List<@Size(max = 100) String> attrs; // 확장속성 1~5 값(선택)

    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 값을 DB 모델로 변환
     * @param codeGrpId 소속 그룹 PK (URL 경로)
     * @param cmmnCodeId 상세 코드 PK (등록이면 null)
     * @return 값이 채워진 Code
     */
    /** 확장속성 i번째 값. 비어 있으면 NULL 로 저장한다 */
    private String attr(int index) {
        return attrs != null && attrs.size() > index ? org.apache.commons.lang3.StringUtils.trimToNull(attrs.get(index)) : null;
    }

    public Code toModel(Long codeGrpId, Long cmmnCodeId) {
        Code code = new Code();
        code.setCmmnCodeId(cmmnCodeId);
        code.setCodeGrpId(codeGrpId);
        code.setCodeVal(codeVal);
        code.setCodeNm(codeNm);
        code.setSortOrdr(sortOrdr);
        code.setUseYn(useYn);
        code.setValidFrom(validFrom);
        code.setValidTo(validTo);
        code.setAttr1(attr(0));
        code.setAttr2(attr(1));
        code.setAttr3(attr(2));
        code.setAttr4(attr(3));
        code.setAttr5(attr(4));
        return code;
    }
}
