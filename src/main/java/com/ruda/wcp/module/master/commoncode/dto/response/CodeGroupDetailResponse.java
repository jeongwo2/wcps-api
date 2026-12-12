package com.ruda.wcp.module.master.commoncode.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import com.ruda.wcp.module.master.commoncode.model.Code;
import com.ruda.wcp.module.master.commoncode.model.CodeGroup;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.commoncode.dto.response.CodeGroupDetailResponse
 * 프로그램 목적: 코드그룹 상세 화면에 그룹 정보와 하위 상세 코드 목록을 한 번에 돌려준다.
 *  - 업무 설명: 상세 화면 = 그룹 정보(등록·변경 이력 포함) + 상세 코드 표
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 상세 응답 항목 정의  2) 그룹 + 코드 목록 조합 변환(of)
 * 코딩 순서 : ① 상세 화면 항목 확인 → ② record 선언 → ③ of() 변환
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
public record CodeGroupDetailResponse(
        Long codeGrpId,
        String codeGrpCode,
        String codeGrpNm,
        String codeGrpDesc,
        String useYn,
        String createdBy,
        LocalDateTime createdAt,
        String updatedBy,
        LocalDateTime updatedAt,
        List<String> attrNames,
        List<CodeResponse> codes) {

    /**
     * 메소드명 : of
     * 하는 일  : 그룹 모델 + 상세 코드 모델 목록 → 상세 응답 DTO
     * @param codeGroup 코드그룹 DB 모델
     * @param codes     상세 코드 DB 모델 목록 (없으면 빈 목록, null 아님)
     * @return 상세 응답 DTO
     */
    public static CodeGroupDetailResponse of(CodeGroup codeGroup, List<Code> codes) {
        return new CodeGroupDetailResponse(
                codeGroup.getCodeGrpId(),
                codeGroup.getCodeGrpCode(),
                codeGroup.getCodeGrpNm(),
                codeGroup.getCodeGrpDesc(),
                codeGroup.getUseYn(),
                codeGroup.getCreatedBy(),
                codeGroup.getCreatedAt(),
                codeGroup.getUpdatedBy(),
                codeGroup.getUpdatedAt(),
                java.util.Arrays.asList(codeGroup.getAttr1Nm(), codeGroup.getAttr2Nm(), codeGroup.getAttr3Nm(), codeGroup.getAttr4Nm(), codeGroup.getAttr5Nm()),
                // Stream + 메서드 참조: 상세 코드 모델 하나하나를 CodeResponse 로 변환해 새 목록으로 만든다
                codes.stream().map(CodeResponse::from).toList());
    }
}

/* ============================================================================
 * [코드 리뷰] 상세 응답 DTO. 데이터 흐름: selectCodeGroup + selectCodeList → of() → JSON (codes 배열 포함).
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) Generic(List<CodeResponse>) : 목록에 담길 타입을 지정해 잘못된 타입이 섞이는 것을 컴파일 단계에서 막는다.
 * 2) Stream.toList() : 변경할 수 없는 목록을 만든다. 응답 데이터가 중간에 실수로 수정되는 것을 막는다.
 * ============================================================================
 */
