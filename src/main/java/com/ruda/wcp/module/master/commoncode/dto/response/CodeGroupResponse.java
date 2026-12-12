package com.ruda.wcp.module.master.commoncode.dto.response;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import com.ruda.wcp.module.master.commoncode.model.CodeGroup;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.commoncode.dto.response.CodeGroupResponse
 * 프로그램 목적: 코드그룹 목록·등록·수정 결과를 화면에 돌려줄 데이터 구조. DB 모델 대신 필요한 항목만 내보낸다.
 *  - 업무 설명: 목록 화면 컬럼 = 코드, 명, 설명, 사용여부, 최종 변경자·일시
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 응답 항목 정의  2) DB 모델 → 응답 변환(from)
 * 코딩 순서 : ① 화면 표시 항목 확인 → ② record 필드 선언 → ③ from() 변환
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
public record CodeGroupResponse(
        Long codeGrpId,
        String codeGrpCode,
        String codeGrpNm,
        String codeGrpDesc,
        String useYn,
        String updatedBy,
        LocalDateTime updatedAt,
        long codeCount,
        List<String> attrNames) {

    public CodeGroupResponse(Long codeGrpId, String codeGrpCode, String codeGrpNm, String codeGrpDesc, String useYn,
            String updatedBy, LocalDateTime updatedAt) {
        this(codeGrpId, codeGrpCode, codeGrpNm, codeGrpDesc, useYn, updatedBy, updatedAt, 0L, List.of());
    }

    /**
     * 메소드명 : from
     * 하는 일  : DB 모델 → 응답 DTO 변환 (정적 팩토리 메서드)
     * @param codeGroup DB 조회 결과
     * @return 응답 DTO
     */
    public static CodeGroupResponse from(CodeGroup codeGroup) {
        return new CodeGroupResponse(
                codeGroup.getCodeGrpId(),
                codeGroup.getCodeGrpCode(),
                codeGroup.getCodeGrpNm(),
                codeGroup.getCodeGrpDesc(),
                codeGroup.getUseYn(),
                codeGroup.getUpdatedBy(),
                codeGroup.getUpdatedAt(),
                codeGroup.getCodeCount() == null ? 0L : codeGroup.getCodeCount(),
                Arrays.asList(codeGroup.getAttr1Nm(), codeGroup.getAttr2Nm(), codeGroup.getAttr3Nm(), codeGroup.getAttr4Nm(), codeGroup.getAttr5Nm()));
    }
}

/* ============================================================================
 * [코드 리뷰] 응답 DTO. 데이터 흐름: Mapper → CodeGroup → from() → JSON {codeGrpId, codeGrpCode, ...}.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) record : 값만 담는 불변 객체를 한 줄로 선언하는 Java 문법. 생성자·getter(codeGrpId())·equals·toString 이 자동 생성된다.
 * 2) 응답 DTO 분리 : DB 모델을 그대로 내보내면 컬럼이 추가될 때 내부 정보까지 노출될 수 있다. 화면에 필요한 항목만 골라 담는다.
 * ============================================================================
 */
